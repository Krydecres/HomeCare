package vn.homecare.notification.service.impl;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.storage.FileStorageService;
import vn.homecare.notification.client.MaskedCallProvider;
import vn.homecare.notification.config.NotificationProperties;
import vn.homecare.notification.dto.request.NotifyCommand;
import vn.homecare.notification.dto.request.RequestMaskedCallRequest;
import vn.homecare.notification.dto.request.SendMessageRequest;
import vn.homecare.notification.dto.response.AttachmentResponse;
import vn.homecare.notification.dto.response.ConversationResponse;
import vn.homecare.notification.dto.response.MaskResult;
import vn.homecare.notification.dto.response.MaskedCallResponse;
import vn.homecare.notification.dto.response.MessageResponse;
import vn.homecare.notification.entity.Conversation;
import vn.homecare.notification.entity.Message;
import vn.homecare.notification.entity.NotificationType;
import vn.homecare.notification.mapper.MessageMapper;
import vn.homecare.notification.repository.ConversationRepository;
import vn.homecare.notification.repository.MessageRepository;
import vn.homecare.notification.security.CurrentAccount;
import vn.homecare.notification.service.ConversationService;
import vn.homecare.notification.service.MessageMaskingService;
import vn.homecare.notification.service.NotificationService;

/**
 * Chat per shift (US-11-003) and masked calls (US-11-004). Participants = customer + caregiver of the shift; staff
 * (DISPATCHER/ADMIN) may read while handling a dispute and every such read is audited.
 */
@Service
public class ConversationServiceImpl implements ConversationService {

    static final String TOPIC = "/topic/conversations/";
    private static final Set<String> STAFF = Set.of("DISPATCHER", "ADMIN");
    private static final Map<String, String> IMAGE_TYPES =
            Map.of("image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");
    private static final Duration ATTACHMENT_LINK = Duration.ofMinutes(5);

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final MessageMaskingService masking;
    private final MessageMapper mapper;
    private final NotificationService notificationService;
    private final MaskedCallProvider callProvider;
    private final FileStorageService storage;
    private final AuditEventRecorder audit;
    private final SimpMessagingTemplate messaging;
    private final NotificationProperties properties;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public ConversationServiceImpl(
            ConversationRepository conversations,
            MessageRepository messages,
            MessageMaskingService masking,
            MessageMapper mapper,
            @org.springframework.context.annotation.Lazy NotificationService notificationService,
            MaskedCallProvider callProvider,
            FileStorageService storage,
            AuditEventRecorder audit,
            SimpMessagingTemplate messaging,
            NotificationProperties properties,
            Clock clock) {
        this.conversations = conversations;
        this.messages = messages;
        this.masking = masking;
        this.mapper = mapper;
        this.notificationService = notificationService;
        this.callProvider = callProvider;
        this.storage = storage;
        this.audit = audit;
        this.messaging = messaging;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ConversationResponse get(Jwt jwt, UUID shiftId) {
        UUID me = CurrentAccount.id(jwt);
        Conversation c = readable(jwt, me, shiftId);
        Instant now = Instant.now(clock);
        Instant[] window = callWindow(c);
        String role = me.equals(c.getCustomerAccountId())
                ? "CUSTOMER"
                : me.equals(c.getCaregiverAccountId()) ? "CAREGIVER" : "STAFF";
        boolean canCall =
                c.isParticipant(me) && window[0] != null && !now.isBefore(window[0]) && now.isBefore(window[1]);
        return new ConversationResponse(shiftId, c.isOpen(now), c.getClosedAt(), canCall, window[0], window[1], role);
    }

    @Override
    @Transactional
    public Page<MessageResponse> messages(Jwt jwt, UUID shiftId, int page, int size) {
        UUID me = CurrentAccount.id(jwt);
        Conversation c = readable(jwt, me, shiftId);
        return messages.findByConversationId(
                        c.getId(), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(m -> toResponse(m, shiftId, me));
    }

    @Override
    @Transactional
    public MessageResponse send(Jwt jwt, UUID shiftId, SendMessageRequest request) {
        UUID me = CurrentAccount.id(jwt);
        Conversation c = participantOnly(me, shiftId);
        if (!c.isOpen(Instant.now(clock))) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "CONVERSATION_CLOSED", "Cuộc trò chuyện đã đóng, chỉ còn xem được.");
        }
        boolean hasText = request.content() != null && !request.content().isBlank();
        if (!hasText && request.attachmentKey() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "MESSAGE_EMPTY", "Tin nhắn trống.");
        }
        if (request.attachmentKey() != null && !request.attachmentKey().startsWith("chat/" + shiftId + "/")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ATTACHMENT_INVALID", "Ảnh không thuộc ca này.");
        }
        MaskResult masked = hasText ? masking.mask(request.content().trim()) : new MaskResult(null, false);
        Message saved =
                messages.save(new Message(c.getId(), me, masked.text(), request.attachmentKey(), masked.masked()));
        MessageResponse response = toResponse(saved, shiftId, me);
        // Realtime for whoever has the chat open; "mine" is recomputed by the client from senderAccountId.
        messaging.convertAndSend(TOPIC + shiftId, (Object) response);
        UUID other = c.otherParticipant(me);
        notificationService.notify(new NotifyCommand(
                other,
                NotificationType.NEW_MESSAGE,
                Map.of("shiftTime", ""),
                (other.equals(c.getCaregiverAccountId()) ? "/caregiver" : "/customer") + "/conversations/" + shiftId,
                null));
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public AttachmentResponse uploadAttachment(Jwt jwt, UUID shiftId, MultipartFile file) {
        UUID me = CurrentAccount.id(jwt);
        Conversation c = participantOnly(me, shiftId);
        if (!c.isOpen(Instant.now(clock))) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "CONVERSATION_CLOSED", "Cuộc trò chuyện đã đóng, chỉ còn xem được.");
        }
        String extension = file == null ? null : IMAGE_TYPES.get(file.getContentType());
        if (extension == null || file.isEmpty() || file.getSize() > 5L * 1024 * 1024) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "ATTACHMENT_INVALID", "Chỉ gửi ảnh JPG, PNG hoặc WEBP tối đa 5 MB.");
        }
        try {
            byte[] bytes = file.getBytes();
            if (!looksLikeImage(bytes, extension)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "ATTACHMENT_INVALID", "Tệp không phải ảnh hợp lệ.");
            }
            String key = "chat/" + shiftId + "/" + UUID.randomUUID() + "." + extension;
            storage.put(properties.chat().attachmentBucket(), key, bytes, file.getContentType());
            return new AttachmentResponse(key);
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ATTACHMENT_INVALID", "Không đọc được tệp.");
        }
    }

    @Override
    @Transactional
    public MaskedCallResponse requestCall(Jwt jwt, RequestMaskedCallRequest request) {
        UUID me = CurrentAccount.id(jwt);
        Conversation c = participantOnly(me, request.shiftId());
        Instant now = Instant.now(clock);
        Instant[] window = callWindow(c);
        if (window[0] == null || now.isBefore(window[0]) || !now.isBefore(window[1])) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "CALL_OUTSIDE_SHIFT_WINDOW",
                    "Chỉ gọi được từ 2 giờ trước đến 2 giờ sau ca làm.");
        }
        MaskedCallProvider.MaskedCallSession session = callProvider.open(c.getShiftId(), me, c.otherParticipant(me));
        audit.record("MASKED_CALL_REQUESTED", "Conversation", c.getId(), null);
        return new MaskedCallResponse(session.dialNumber(), session.extension(), session.expiresAt());
    }

    @Override
    @Transactional
    public void open(
            UUID shiftId, UUID bookingId, UUID customerAccountId, UUID caregiverAccountId, Instant start, Instant end) {
        Conversation c = conversations
                .findByShiftId(shiftId)
                .orElseGet(() -> conversations.save(
                        new Conversation(shiftId, bookingId, customerAccountId, caregiverAccountId)));
        c.assign(customerAccountId, caregiverAccountId);
        c.schedule(start, end);
        c.closeAt(null);
    }

    @Override
    @Transactional
    public void closeAfter(UUID shiftId, Instant shiftEnd) {
        conversations.findByShiftId(shiftId).ifPresent(c -> {
            c.schedule(null, shiftEnd);
            c.closeAt(shiftEnd.plus(properties.chat().openAfterShift()));
        });
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canWatch(UUID accountId, List<String> roles, UUID shiftId) {
        if (roles != null && roles.stream().anyMatch(STAFF::contains)) {
            return true;
        }
        return conversations
                .findByShiftId(shiftId)
                .map(c -> c.isParticipant(accountId))
                .orElse(false);
    }

    private Conversation participantOnly(UUID me, UUID shiftId) {
        Conversation c = conversations.findByShiftId(shiftId).orElseThrow(ConversationServiceImpl::notParticipant);
        if (!c.isParticipant(me)) {
            throw notParticipant();
        }
        return c;
    }

    /** Participants, or staff reading for a dispute – the staff read is audited (US-11-003). */
    private Conversation readable(Jwt jwt, UUID me, UUID shiftId) {
        Conversation c = conversations.findByShiftId(shiftId).orElseThrow(ConversationServiceImpl::notParticipant);
        if (c.isParticipant(me)) {
            return c;
        }
        if (CurrentAccount.roles(jwt).stream().anyMatch(STAFF::contains)) {
            audit.record("CONVERSATION_VIEWED", "Conversation", c.getId(), "Xử lý khiếu nại / tranh chấp");
            return c;
        }
        throw notParticipant();
    }

    private Instant[] callWindow(Conversation c) {
        Duration margin = properties.chat().callWindow();
        if (c.getShiftStartAt() == null) {
            return new Instant[] {null, null};
        }
        Instant end = c.getShiftEndAt() == null ? c.getShiftStartAt() : c.getShiftEndAt();
        return new Instant[] {c.getShiftStartAt().minus(margin), end.plus(margin)};
    }

    private MessageResponse toResponse(Message m, UUID shiftId, UUID me) {
        String url = m.getAttachmentKey() == null
                ? null
                : storage.presignedGetUrl(properties.chat().attachmentBucket(), m.getAttachmentKey(), ATTACHMENT_LINK);
        return mapper.toResponse(m, shiftId, m.getSenderAccountId().equals(me), url);
    }

    /** Magic bytes, so a renamed file is refused (security: upload, R-35). */
    static boolean looksLikeImage(byte[] b, String extension) {
        return switch (extension) {
            case "jpg" -> b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case "png" -> b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
            case "webp" -> b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[8] == 'W' && b[9] == 'E';
            default -> false;
        };
    }

    private static BusinessException notParticipant() {
        return new BusinessException(
                HttpStatus.FORBIDDEN, "NOT_PARTICIPANT", "Bạn không thuộc ca này nên không xem được cuộc trò chuyện.");
    }
}
