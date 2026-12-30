package vn.homecare.notification.service.impl;

import java.text.NumberFormat;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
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
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.JsonNode;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.notification.dto.request.NotificationSearchRequest;
import vn.homecare.notification.dto.request.NotifyCommand;
import vn.homecare.notification.dto.response.NotificationResponse;
import vn.homecare.notification.dto.response.RenderedTemplate;
import vn.homecare.notification.dto.response.UnreadCountResponse;
import vn.homecare.notification.entity.DeliveryAttempt;
import vn.homecare.notification.entity.DeliveryChannel;
import vn.homecare.notification.entity.DeliveryStatus;
import vn.homecare.notification.entity.Notification;
import vn.homecare.notification.entity.NotificationType;
import vn.homecare.notification.event.EventFields;
import vn.homecare.notification.mapper.NotificationMapper;
import vn.homecare.notification.repository.DeliveryAttemptRepository;
import vn.homecare.notification.repository.NotificationRepository;
import vn.homecare.notification.security.CurrentAccount;
import vn.homecare.notification.service.ConversationService;
import vn.homecare.notification.service.DeliveryService;
import vn.homecare.notification.service.EmergencyLinkService;
import vn.homecare.notification.service.NotificationService;
import vn.homecare.notification.service.PreferenceService;
import vn.homecare.notification.service.RecipientDirectoryService;
import vn.homecare.notification.service.TemplateService;

/**
 * Notification center + event fan-out (US-11-001, US-11-006, US-11-007). For every notification: one in-app row, a
 * realtime copy on {@code /user/queue/notifications}, a Web Push attempt; e-mail for transactional types; SMS + e-mail
 * fallback for critical types, sent right after commit (SOS goes out on every channel in parallel).
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    static final String USER_QUEUE = "/queue/notifications";
    static final String INCIDENT_TOPIC = "/topic/incidents";
    private static final Set<NotificationType> EMAIL_TYPES = EnumSet.of(
            NotificationType.WELCOME,
            NotificationType.DOCUMENT_RENEWAL_DUE,
            NotificationType.BOOKING_CREATED,
            NotificationType.PAYMENT_SUCCEEDED,
            NotificationType.PAYMENT_REFUNDED,
            NotificationType.PASSWORD_CHANGED,
            NotificationType.ACCOUNT_LOCKED,
            NotificationType.NEW_LOGIN);
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter SHIFT_TIME =
            DateTimeFormatter.ofPattern("HH:mm dd/MM").withZone(VIETNAM);

    private final NotificationRepository notifications;
    private final DeliveryAttemptRepository attempts;
    private final PreferenceService preferences;
    private final TemplateService templates;
    private final DeliveryService delivery;
    private final ConversationService conversations;
    private final RecipientDirectoryService directory;
    private final EmergencyLinkService emergencyLinks;
    private final SimpMessagingTemplate messaging;
    private final NotificationMapper mapper;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public NotificationServiceImpl(
            NotificationRepository notifications,
            DeliveryAttemptRepository attempts,
            PreferenceService preferences,
            TemplateService templates,
            DeliveryService delivery,
            ConversationService conversations,
            RecipientDirectoryService directory,
            EmergencyLinkService emergencyLinks,
            SimpMessagingTemplate messaging,
            NotificationMapper mapper,
            Clock clock) {
        this.notifications = notifications;
        this.attempts = attempts;
        this.preferences = preferences;
        this.templates = templates;
        this.delivery = delivery;
        this.conversations = conversations;
        this.directory = directory;
        this.emergencyLinks = emergencyLinks;
        this.messaging = messaging;
        this.mapper = mapper;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ notification center (API-SV12-001/002)

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> search(Jwt jwt, NotificationSearchRequest request) {
        UUID accountId = CurrentAccount.id(jwt);
        PageRequest page = PageRequest.of(
                request.pageOrDefault(), request.sizeOrDefault(), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Notification> found = Boolean.TRUE.equals(request.unreadOnly())
                ? notifications.findByAccountIdAndReadAtIsNull(accountId, page)
                : notifications.findByAccountId(accountId, page);
        return found.map(mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public UnreadCountResponse unreadCount(Jwt jwt) {
        return new UnreadCountResponse(notifications.countByAccountIdAndReadAtIsNull(CurrentAccount.id(jwt)));
    }

    @Override
    @Transactional
    public void markRead(Jwt jwt, UUID notificationId) {
        notifications
                .findByIdAndAccountId(notificationId, CurrentAccount.id(jwt))
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND", "Không tìm thấy thông báo."))
                .markRead(Instant.now(clock));
    }

    @Override
    @Transactional
    public void markAllRead(Jwt jwt) {
        notifications.markAllRead(CurrentAccount.id(jwt), Instant.now(clock));
    }

    // ------------------------------------------------------------------ fan-out

    @Override
    @Transactional
    public Optional<UUID> notify(NotifyCommand command) {
        if (command.accountId() == null || !preferences.isEnabled(command.accountId(), command.type())) {
            return Optional.empty();
        }
        if (command.sourceEventId() != null
                && notifications.existsBySourceEventIdAndAccountIdAndType(
                        command.sourceEventId(), command.accountId(), command.type())) {
            return Optional.empty();
        }
        Map<String, String> vars = command.variables() == null ? Map.of() : command.variables();
        RenderedTemplate text = templates.render(command.type().name(), DeliveryChannel.IN_APP, null, vars);
        Notification notification = notifications.save(new Notification(
                command.accountId(),
                command.type(),
                text.title(),
                text.body(),
                command.deepLink(),
                command.sourceEventId()));
        Instant now = Instant.now(clock);

        List<DeliveryAttempt> queued = new ArrayList<>();
        queued.add(attempts.save(DeliveryAttempt.queued(notification.getId(), DeliveryChannel.WEB_PUSH, now)));
        if (command.type().critical()) {
            queued.add(attempts.save(DeliveryAttempt.queued(notification.getId(), DeliveryChannel.SMS, now)));
        }
        if (command.type().critical() || EMAIL_TYPES.contains(command.type())) {
            queued.add(attempts.save(DeliveryAttempt.queued(notification.getId(), DeliveryChannel.EMAIL, now)));
        }
        attempts.save(DeliveryAttempt.done(notification.getId(), DeliveryChannel.WEBSOCKET, DeliveryStatus.SENT, now));

        NotificationResponse realtime = mapper.toResponse(notification);
        List<UUID> urgentIds = command.type().critical()
                ? queued.stream().map(DeliveryAttempt::getId).toList()
                : List.of();
        afterCommit(() -> {
            messaging.convertAndSendToUser(command.accountId().toString(), USER_QUEUE, realtime);
            if (!urgentIds.isEmpty()) {
                delivery.deliverNow(urgentIds);
            }
        });
        return Optional.of(notification.getId());
    }

    // ------------------------------------------------------------------ events (09_Service_Catalog SV12)

    @Override
    @Transactional
    public void handleEvent(EventEnvelope<JsonNode> event) {
        JsonNode p = event.payload();
        UUID eventId = event.eventId();
        directory.apply(event);
        UUID customer = EventFields.customerAccount(p);
        UUID caregiver = EventFields.uuid(p, "caregiverAccountId");
        UUID bookingId = EventFields.uuid(p, "bookingId");
        UUID shiftId = EventFields.uuid(p, "shiftId");
        Map<String, String> vars = new HashMap<>();
        vars.put(
                "bookingCode",
                text(
                        p,
                        "bookingCode",
                        bookingId == null ? "" : bookingId.toString().substring(0, 8)));
        Instant start = EventFields.instant(p, "startTime");
        vars.put("shiftTime", start == null ? "" : SHIFT_TIME.format(start));
        vars.put("time", SHIFT_TIME.format(event.occurredAt()));
        String bookingLink = bookingId == null ? "/customer/bookings" : "/customer/bookings/" + bookingId;
        String shiftLink = shiftId == null ? "/caregiver/schedule" : "/caregiver/shifts/" + shiftId;

        switch (event.eventType()) {
            case "account.registered" ->
                send(EventFields.uuid(p, "accountId"), NotificationType.WELCOME, vars, "/", eventId);
            case "account.new-login" ->
                send(EventFields.uuid(p, "accountId"), NotificationType.NEW_LOGIN, vars, "/account", eventId);
            case "account.password-reset" ->
                send(EventFields.uuid(p, "accountId"), NotificationType.PASSWORD_CHANGED, vars, "/account", eventId);
            case "account.locked" ->
                send(EventFields.uuid(p, "accountId"), NotificationType.ACCOUNT_LOCKED, vars, "/", eventId);
            case "booking.created" -> send(customer, NotificationType.BOOKING_CREATED, vars, bookingLink, eventId);
            case "booking.cancelled" -> {
                send(customer, NotificationType.BOOKING_CANCELLED, vars, bookingLink, eventId);
                send(caregiver, NotificationType.BOOKING_CANCELLED, vars, shiftLink, eventId);
                if (shiftId != null) {
                    conversations.closeAfter(shiftId, event.occurredAt());
                }
            }
            case "shift.caregiver-cancelled" -> {
                Instant cancelledStart = EventFields.instant(p, "startAt");
                if (cancelledStart != null) vars.put("shiftTime", SHIFT_TIME.format(cancelledStart));
                send(customer, NotificationType.REPLACEMENT_SEARCH_STARTED, vars, bookingLink, eventId);
            }
            case "shift.replacement-started" ->
                send(customer, NotificationType.REPLACEMENT_SEARCH_STARTED, vars, bookingLink, eventId);
            case "booking.replacement-unfilled" ->
                send(customer, NotificationType.REPLACEMENT_UNFILLED, vars, bookingLink, eventId);
            case "booking.no-match" -> send(customer, NotificationType.BOOKING_NO_MATCH, vars, bookingLink, eventId);
            case "dispatch.recurring-backup-proposed" ->
                send(customer, NotificationType.RECURRING_BACKUP_PROPOSED, vars, bookingLink, eventId);
            case "dispatch.recurring-primary-left" ->
                send(customer, NotificationType.RECURRING_PRIMARY_LEFT, vars, bookingLink, eventId);
            case "catalog.compensation-voucher-issued" -> {
                vars.put("voucherCode", text(p, "code", ""));
                vars.put(
                        "voucherAmount",
                        NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
                                .format(p.path("amountVnd").asLong()));
                send(customer, NotificationType.COMPENSATION_VOUCHER, vars, "/customer/bookings", eventId);
            }
            case "dispatch.assigned" -> {
                if (shiftId != null && customer != null && caregiver != null) {
                    conversations.open(
                            shiftId, bookingId, customer, caregiver, start, EventFields.instant(p, "endTime"));
                }
                send(customer, NotificationType.BOOKING_MATCHED, vars, bookingLink, eventId);
                send(caregiver, NotificationType.BOOKING_MATCHED, vars, shiftLink, eventId);
            }
            case "offer.sent" -> {
                UUID offerId = EventFields.uuid(p, "offerId");
                send(
                        caregiver != null ? caregiver : EventFields.uuid(p, "accountId"),
                        NotificationType.SHIFT_OFFER,
                        vars,
                        offerId == null ? "/caregiver" : "/caregiver/offers/" + offerId,
                        eventId);
            }
            case "dispatch.manual-escalated" -> {
                Set<UUID> dispatchers = new LinkedHashSet<>(directory.audience(List.of("DISPATCHER"), null, null));
                p.path("partnerAccountIds").forEach(account -> {
                    try {
                        UUID partner = UUID.fromString(account.asString());
                        if (!dispatchers.contains(partner)) {
                            send(partner, NotificationType.MANUAL_DISPATCH, vars, "/partner", eventId);
                        }
                    } catch (IllegalArgumentException ignored) {
                        // Ignore malformed optional recipients; dispatchers still receive the alert.
                    }
                });
                dispatchers.forEach(
                        account -> send(account, NotificationType.MANUAL_DISPATCH, vars, "/dispatch", eventId));
            }
            case "shift.started" -> send(customer, NotificationType.CAREGIVER_ON_THE_WAY, vars, bookingLink, eventId);
            case "care.checked-in" -> send(customer, NotificationType.CHECKED_IN, vars, liveLink(shiftId), eventId);
            case "care.checked-out" -> send(customer, NotificationType.CHECKED_OUT, vars, liveLink(shiftId), eventId);
            case "care.report-ready" ->
                send(
                        customer,
                        NotificationType.CARE_REPORT_READY,
                        vars,
                        shiftId == null ? bookingLink : "/customer/shifts/" + shiftId + "/report",
                        eventId);
            case "care.vital-alert" -> send(customer, NotificationType.VITAL_ALERT, vars, liveLink(shiftId), eventId);
            case "shift.completed" -> {
                if (shiftId != null) {
                    Instant end = EventFields.instant(p, "completedAt");
                    conversations.closeAfter(shiftId, end == null ? event.occurredAt() : end);
                }
            }
            case "payment.succeeded" -> {
                vars.put("amount", vnd(p));
                send(customer, NotificationType.PAYMENT_SUCCEEDED, vars, "/customer/payments", eventId);
            }
            case "payment.failed" ->
                send(customer, NotificationType.PAYMENT_FAILED, vars, "/customer/payments", eventId);
            case "payment.refunded" -> {
                vars.put("amount", vnd(p));
                send(customer, NotificationType.PAYMENT_REFUNDED, vars, "/customer/payments", eventId);
            }
            case "incident.sos-raised" -> sos(event, p, customer, caregiver, vars);
            case "care.no-show-detected" -> {
                send(customer, NotificationType.NO_SHOW, vars, bookingLink, eventId);
                emergencyLinks.alertEmergencyContacts(EventFields.uuid(p, "careRecipientId"), "NO_SHOW", true);
            }
            case "caregiver.verified" ->
                send(EventFields.caregiverAccount(p), NotificationType.PROFILE_APPROVED, vars, "/caregiver", eventId);
            case "caregiver.verification-updated" -> {
                vars.put("reviewStatus", text(p, "status", ""));
                send(
                        EventFields.caregiverAccount(p),
                        NotificationType.PROFILE_REVIEW_UPDATE,
                        vars,
                        "/caregiver-setup/status",
                        eventId);
            }
            case "caregiver.license-expiring" -> {
                vars.put("daysRemaining", text(p, "daysRemaining", ""));
                send(caregiver, NotificationType.DOCUMENT_RENEWAL_DUE, vars, "/caregiver-setup/documents", eventId);
            }
            default -> {
                // routing keys only used for the audience read model
            }
        }
    }

    /** SOS: everyone concerned on every channel at once + dispatcher board + emergency contacts (US-11-006/007). */
    private void sos(
            EventEnvelope<JsonNode> event, JsonNode p, UUID customer, UUID caregiver, Map<String, String> vars) {
        UUID incidentId = EventFields.uuid(p, "incidentId");
        UUID raisedBy = EventFields.uuid(p, "raisedByAccountId");
        String link = incidentId == null ? "/dispatch/incidents" : "/dispatch/incidents/" + incidentId;
        Set<UUID> recipients = new LinkedHashSet<>(directory.audience(List.of("DISPATCHER"), null, null));
        for (UUID dispatcher : recipients) {
            send(dispatcher, NotificationType.SOS, vars, link, event.eventId());
        }
        for (UUID person : new UUID[] {customer, caregiver}) {
            if (person != null && !person.equals(raisedBy)) {
                send(person, NotificationType.SOS, vars, "/", event.eventId());
            }
        }
        Map<String, Object> board = new HashMap<>();
        board.put("incidentId", incidentId);
        board.put("shiftId", EventFields.uuid(p, "shiftId"));
        board.put("priority", text(p, "priority", "P1"));
        board.put("occurredAt", event.occurredAt());
        afterCommit(() -> messaging.convertAndSend(INCIDENT_TOPIC, (Object) board));
        emergencyLinks.alertEmergencyContacts(EventFields.uuid(p, "careRecipientId"), "SOS", false);
    }

    private void send(UUID accountId, NotificationType type, Map<String, String> vars, String link, UUID eventId) {
        if (accountId != null) {
            notify(new NotifyCommand(accountId, type, vars, link, eventId));
        }
    }

    private static String liveLink(UUID shiftId) {
        return shiftId == null ? "/customer/bookings" : "/customer/shifts/" + shiftId + "/live";
    }

    private static String vnd(JsonNode p) {
        long amount = p.path("amount").asLong(0);
        return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(amount) + " ₫";
    }

    private static String text(JsonNode p, String field, String fallback) {
        String value = EventFields.text(p, field);
        return value == null ? fallback : value;
    }

    private static void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
