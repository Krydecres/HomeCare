package vn.homecare.notification.service.impl;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.notification.client.AccountContactView;
import vn.homecare.notification.client.EmailSender;
import vn.homecare.notification.client.IdentityAccountClient;
import vn.homecare.notification.client.SmsSender;
import vn.homecare.notification.client.WebPushSender;
import vn.homecare.notification.client.WebPushTarget;
import vn.homecare.notification.config.NotificationProperties;
import vn.homecare.notification.dto.response.RenderedTemplate;
import vn.homecare.notification.entity.DeliveryAttempt;
import vn.homecare.notification.entity.DeliveryChannel;
import vn.homecare.notification.entity.Notification;
import vn.homecare.notification.repository.DeliveryAttemptRepository;
import vn.homecare.notification.repository.NotificationRepository;
import vn.homecare.notification.service.DeliveryService;
import vn.homecare.notification.service.TemplateService;
import vn.homecare.notification.service.WebPushKeyService;

/**
 * Sends queued attempts (US-11-007): Web Push to every browser of the account, e-mail and SMS fallback. A failure is
 * retried with backoff (1 min, 5 min) and marked FAILED after 3 tries – logged as an alert for operators. Contact data
 * comes from identity-service at send time and is never stored or logged here (R-17).
 */
@Service
public class DeliveryServiceImpl implements DeliveryService {

    private static final Logger log = LoggerFactory.getLogger(DeliveryServiceImpl.class);
    private static final int BATCH = 50;

    private final DeliveryAttemptRepository attempts;
    private final NotificationRepository notifications;
    private final IdentityAccountClient identity;
    private final CircuitBreakerFactory<?, ?> circuitBreakers;
    private final WebPushSender webPushSender;
    private final WebPushKeyService webPushKeys;
    private final EmailSender emailSender;
    private final SmsSender smsSender;
    private final TemplateService templates;
    private final JsonMapper jsonMapper;
    private final NotificationProperties properties;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public DeliveryServiceImpl(
            DeliveryAttemptRepository attempts,
            NotificationRepository notifications,
            IdentityAccountClient identity,
            CircuitBreakerFactory<?, ?> circuitBreakers,
            WebPushSender webPushSender,
            WebPushKeyService webPushKeys,
            EmailSender emailSender,
            SmsSender smsSender,
            TemplateService templates,
            JsonMapper jsonMapper,
            NotificationProperties properties,
            Clock clock) {
        this.attempts = attempts;
        this.notifications = notifications;
        this.identity = identity;
        this.circuitBreakers = circuitBreakers;
        this.webPushSender = webPushSender;
        this.webPushKeys = webPushKeys;
        this.emailSender = emailSender;
        this.smsSender = smsSender;
        this.templates = templates;
        this.jsonMapper = jsonMapper;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public int deliverDue() {
        List<DeliveryAttempt> due = attempts.findDue(Instant.now(clock), Limit.of(BATCH));
        due.forEach(this::deliver);
        return due.size();
    }

    @Override
    @Transactional
    public void deliverNow(List<UUID> attemptIds) {
        attempts.findAllById(attemptIds).stream()
                .filter(a -> a.getStatus() == vn.homecare.notification.entity.DeliveryStatus.QUEUED)
                .forEach(this::deliver);
    }

    void deliver(DeliveryAttempt attempt) {
        Notification notification =
                notifications.findById(attempt.getNotificationId()).orElse(null);
        if (notification == null) {
            attempt.skipped("NOTIFICATION_GONE");
            return;
        }
        Instant now = Instant.now(clock);
        try {
            String outcome = switch (attempt.getChannel()) {
                case WEB_PUSH -> webPush(notification);
                case EMAIL -> email(notification);
                case SMS -> sms(notification);
                default -> "OK";
            };
            if ("OK".equals(outcome)) {
                attempt.succeeded(now);
            } else {
                attempt.skipped(outcome);
            }
        } catch (RuntimeException e) {
            String code =
                    e.getMessage() != null && e.getMessage().matches("[A-Z_]{3,40}") ? e.getMessage() : "SEND_ERROR";
            attempt.failed(code, now);
            if (attempt.getStatus() == vn.homecare.notification.entity.DeliveryStatus.FAILED) {
                log.warn(
                        "ALERT delivery failed after {} attempts: notification={} channel={} type={} code={}",
                        attempt.getAttempt(),
                        notification.getId(),
                        attempt.getChannel(),
                        notification.getType(),
                        code);
            }
        }
    }

    private String webPush(Notification notification) {
        List<WebPushTarget> targets = call(() -> identity.webPushSubscriptions(notification.getAccountId()));
        if (targets == null || targets.isEmpty()) {
            return "NO_SUBSCRIPTION";
        }
        RenderedTemplate text = templates.render(
                notification.getType().name(),
                DeliveryChannel.WEB_PUSH,
                null,
                Map.of("title", notification.getTitle(), "body", notification.getBody()));
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("id", notification.getId().toString());
        message.put("type", notification.getType().name());
        // Push text shows on the lock screen: the IN_APP title/body never contain health data (US-11-001).
        message.put(
                "title",
                notification.getType() == vn.homecare.notification.entity.NotificationType.BROADCAST
                        ? notification.getTitle()
                        : text.title());
        message.put(
                "body",
                notification.getType() == vn.homecare.notification.entity.NotificationType.BROADCAST
                        ? notification.getBody()
                        : text.body());
        message.put("url", notification.getDeepLink() == null ? "/" : notification.getDeepLink());
        byte[] payload = jsonMapper.writeValueAsString(message).getBytes(StandardCharsets.UTF_8);
        boolean urgent = notification.getType().critical();
        int delivered = 0;
        int failures = 0;
        for (WebPushTarget target : targets) {
            int status = webPushSender.send(webPushKeys.keys(), target, payload, urgent);
            if (status >= 200 && status < 300) {
                delivered++;
            } else if (status == 404 || status == 410) {
                call(() -> {
                    identity.removeWebPushSubscription(target.id());
                    return null;
                });
            } else {
                failures++;
            }
        }
        if (delivered > 0) {
            return "OK";
        }
        if (failures > 0) {
            throw new IllegalStateException("PUSH_SERVICE_ERROR");
        }
        return "SUBSCRIPTION_EXPIRED";
    }

    private String email(Notification notification) {
        AccountContactView contact = call(() -> identity.contact(notification.getAccountId()));
        if (contact == null || contact.email() == null || contact.email().isBlank()) {
            return "NO_EMAIL";
        }
        RenderedTemplate text = templates.render(
                notification.getType().name(),
                DeliveryChannel.EMAIL,
                contact.language(),
                Map.of(
                        "name", contact.displayName() == null ? "" : contact.displayName(),
                        "title", notification.getTitle(),
                        "body", notification.getBody()));
        String link = properties.webUrl() + (notification.getDeepLink() == null ? "/" : notification.getDeepLink());
        String html = """
                <!doctype html><html lang="vi"><body style="font-family:Arial,sans-serif;color:#1f2933">
                <h2 style="color:#1C5D6B">%s</h2><p>%s</p>
                <p><a href="%s" style="background:#1C5D6B;color:#fff;padding:10px 16px;border-radius:6px;\
                text-decoration:none">Mở HomeCare</a></p>
                <p style="font-size:12px;color:#6b7280">Email tự động từ HomeCare, vui lòng không trả lời.</p>
                </body></html>
                """.formatted(
                HtmlUtils.htmlEscape(text.title()), HtmlUtils.htmlEscape(text.body()), HtmlUtils.htmlEscape(link));
        String unsubscribe =
                notification.getType().mandatory() ? null : properties.webUrl() + "/notifications/settings";
        emailSender.send(contact.email(), text.title(), html, unsubscribe);
        return "OK";
    }

    private String sms(Notification notification) {
        AccountContactView contact = call(() -> identity.contact(notification.getAccountId()));
        if (contact == null || contact.phone() == null || contact.phone().isBlank()) {
            return "NO_PHONE";
        }
        RenderedTemplate text = templates.render(
                notification.getType().name(),
                DeliveryChannel.SMS,
                contact.language(),
                Map.of("title", notification.getTitle(), "body", notification.getBody()));
        String sms = "HomeCare: " + text.body();
        smsSender.send(contact.phone(), sms.length() > 320 ? sms.substring(0, 320) : sms);
        return "OK";
    }

    /** identity-service through a circuit breaker (Resilience4j); open circuit = retry later. */
    private <T> T call(Supplier<T> supplier) {
        return circuitBreakers.create("identity-service").run(supplier, error -> {
            throw new IllegalStateException("IDENTITY_UNAVAILABLE", error);
        });
    }
}
