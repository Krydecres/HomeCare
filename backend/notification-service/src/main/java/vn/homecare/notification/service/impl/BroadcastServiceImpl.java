package vn.homecare.notification.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.notification.config.NotificationProperties;
import vn.homecare.notification.dto.request.CreateBroadcastRequest;
import vn.homecare.notification.dto.request.NotifyCommand;
import vn.homecare.notification.dto.response.BroadcastResponse;
import vn.homecare.notification.entity.Broadcast;
import vn.homecare.notification.entity.BroadcastStatus;
import vn.homecare.notification.entity.NotificationType;
import vn.homecare.notification.mapper.NotificationMapper;
import vn.homecare.notification.repository.BroadcastRepository;
import vn.homecare.notification.repository.NotificationRepository;
import vn.homecare.notification.security.CurrentAccount;
import vn.homecare.notification.service.BroadcastService;
import vn.homecare.notification.service.NotificationService;
import vn.homecare.notification.service.RecipientDirectoryService;

/**
 * Broadcast (US-13-007): audience = roles + wards + services from the recipient read model, preview of the recipient
 * count, schedule, and anti-spam limits – at most {@code max-per-day} broadcasts a day and
 * {@code max-per-recipient-per-week} per person (extra ones are skipped for that person).
 */
@Service
public class BroadcastServiceImpl implements BroadcastService {

    private final BroadcastRepository broadcasts;
    private final NotificationRepository notifications;
    private final RecipientDirectoryService directory;
    private final NotificationService notificationService;
    private final NotificationMapper mapper;
    private final AuditEventRecorder audit;
    private final JsonMapper jsonMapper;
    private final NotificationProperties properties;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public BroadcastServiceImpl(
            BroadcastRepository broadcasts,
            NotificationRepository notifications,
            RecipientDirectoryService directory,
            NotificationService notificationService,
            NotificationMapper mapper,
            AuditEventRecorder audit,
            JsonMapper jsonMapper,
            NotificationProperties properties,
            Clock clock) {
        this.broadcasts = broadcasts;
        this.notifications = notifications;
        this.directory = directory;
        this.notificationService = notificationService;
        this.mapper = mapper;
        this.audit = audit;
        this.jsonMapper = jsonMapper;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public BroadcastResponse create(Jwt jwt, CreateBroadcastRequest request) {
        List<UUID> audience = directory.audience(request.roles(), request.wardCodes(), request.careServiceIds());
        Instant now = Instant.now(clock);
        Instant when = request.scheduledAt() == null ? now : request.scheduledAt();
        if (Boolean.TRUE.equals(request.previewOnly())) {
            return new BroadcastResponse(null, request.title(), "PREVIEW", when, null, audience.size(), 0, true);
        }
        if (broadcasts.countByCreatedAtAfter(now.minus(Duration.ofDays(1)))
                >= properties.broadcast().maxPerDay()) {
            throw new BusinessException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "BROADCAST_RATE_LIMITED",
                    "Đã đạt số lần gửi thông báo hàng loạt tối đa trong 24 giờ.");
        }
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("roles", request.roles());
        filter.put("wardCodes", request.wardCodes() == null ? Set.of() : request.wardCodes());
        filter.put("careServiceIds", request.careServiceIds() == null ? Set.of() : request.careServiceIds());
        Broadcast broadcast = broadcasts.save(new Broadcast(
                jsonMapper.writeValueAsString(filter),
                request.title().trim(),
                request.body().trim(),
                when,
                audience.size(),
                CurrentAccount.id(jwt)));
        audit.record("BROADCAST_CREATED", "Broadcast", broadcast.getId(), "recipients=" + audience.size());
        if (!when.isAfter(now)) {
            send(broadcast);
        }
        return mapper.toBroadcastResponse(broadcast);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BroadcastResponse> list(int page, int size) {
        return broadcasts
                .findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))
                .map(mapper::toBroadcastResponse);
    }

    @Override
    @Transactional
    public int sendDue() {
        List<Broadcast> due =
                broadcasts.findByStatusAndScheduledAtLessThanEqual(BroadcastStatus.SCHEDULED, Instant.now(clock));
        due.forEach(this::send);
        return due.size();
    }

    private void send(Broadcast broadcast) {
        JsonNode filter = jsonMapper.readTree(broadcast.getAudienceFilter());
        List<String> roles = strings(filter.path("roles"));
        List<String> wards = strings(filter.path("wardCodes"));
        List<UUID> services = strings(filter.path("careServiceIds")).stream()
                .map(UUID::fromString)
                .toList();
        Instant weekAgo = Instant.now(clock).minus(Duration.ofDays(7));
        int sent = 0;
        for (UUID accountId : directory.audience(roles, wards, services)) {
            if (notifications.countByAccountIdAndTypeAndCreatedAtAfter(accountId, NotificationType.BROADCAST, weekAgo)
                    >= properties.broadcast().maxPerRecipientPerWeek()) {
                continue;
            }
            boolean created = notificationService
                    .notify(new NotifyCommand(
                            accountId,
                            NotificationType.BROADCAST,
                            Map.of("title", broadcast.getTitle(), "body", broadcast.getBody()),
                            "/",
                            broadcast.getId()))
                    .isPresent();
            if (created) {
                sent++;
            }
        }
        broadcast.sent(sent, Instant.now(clock));
    }

    private static List<String> strings(JsonNode array) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        array.forEach(n -> out.add(n.asString()));
        return out;
    }
}
