package vn.homecare.notification.service.impl;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.security.LookupHasher;
import vn.homecare.notification.client.CareContextClient;
import vn.homecare.notification.client.CareContextView;
import vn.homecare.notification.client.SmsSender;
import vn.homecare.notification.config.NotificationProperties;
import vn.homecare.notification.dto.response.EmergencyLinkResponse;
import vn.homecare.notification.entity.EmergencyLink;
import vn.homecare.notification.repository.EmergencyLinkRepository;
import vn.homecare.notification.service.EmergencyLinkService;

/**
 * US-11-006: SOS, no-show of someone living alone, welfare check → SMS (mock) to every emergency contact with a
 * one-time link valid 24 h. Only the SHA-256/HMAC of the token is stored; the page shows the minimum (no address, no
 * health data).
 */
@Service
public class EmergencyLinkServiceImpl implements EmergencyLinkService {

    private static final Logger log = LoggerFactory.getLogger(EmergencyLinkServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmergencyLinkRepository repository;
    private final CareContextClient careContextClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakers;
    private final SmsSender smsSender;
    private final LookupHasher hasher;
    private final NotificationProperties properties;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public EmergencyLinkServiceImpl(
            EmergencyLinkRepository repository,
            CareContextClient careContextClient,
            CircuitBreakerFactory<?, ?> circuitBreakers,
            SmsSender smsSender,
            LookupHasher hasher,
            NotificationProperties properties,
            Clock clock) {
        this.repository = repository;
        this.careContextClient = careContextClient;
        this.circuitBreakers = circuitBreakers;
        this.smsSender = smsSender;
        this.hasher = hasher;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public int alertEmergencyContacts(UUID careRecipientId, String reason, boolean onlyIfLivesAlone) {
        if (careRecipientId == null) {
            return 0;
        }
        CareContextView context = circuitBreakers
                .create("customer-service")
                .run(() -> careContextClient.careContext(careRecipientId), error -> {
                    log.warn(
                            "Care context unavailable for emergency SMS: {}",
                            error.getClass().getSimpleName());
                    return null;
                });
        if (context == null || (onlyIfLivesAlone && !context.livesAlone())) {
            return 0;
        }
        List<CareContextView.EmergencyContactView> contacts =
                context.emergencyContacts() == null ? List.of() : context.emergencyContacts();
        String message = messageFor(reason);
        int sent = 0;
        for (CareContextView.EmergencyContactView contact : contacts) {
            if (contact.phone() == null || contact.phone().isBlank()) {
                continue;
            }
            byte[] raw = new byte[24];
            RANDOM.nextBytes(raw);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
            repository.save(new EmergencyLink(
                    hasher.hash(token),
                    reason,
                    careRecipientId,
                    message,
                    properties.hotline(),
                    Instant.now(clock).plus(properties.emergencyLinkValidity())));
            smsSender.send(
                    contact.phone(),
                    "HomeCare: " + message + " Chi tiết: " + properties.webUrl() + "/e/" + token + " – Gọi "
                            + properties.hotline());
            sent++;
        }
        return sent;
    }

    @Override
    @Transactional
    public EmergencyLinkResponse open(String token) {
        Instant now = Instant.now(clock);
        EmergencyLink link = token == null || token.length() > 64
                ? null
                : repository.findByTokenHash(hasher.hash(token)).orElse(null);
        if (link == null || !link.usable(now)) {
            throw new BusinessException(
                    HttpStatus.NOT_FOUND, "EMERGENCY_LINK_INVALID", "Liên kết không tồn tại, đã dùng hoặc đã hết hạn.");
        }
        link.use(now);
        return new EmergencyLinkResponse(link.getReason(), link.getMessage(), link.getHotline(), link.getExpiresAt());
    }

    static String messageFor(String reason) {
        return switch (reason) {
            case "SOS" -> "Người thân của bạn vừa gửi yêu cầu hỗ trợ khẩn cấp. Điều phối viên đang xử lý.";
            case "NO_SHOW" ->
                "Nhân viên chăm sóc chưa có mặt đúng giờ tại nhà người thân của bạn. HomeCare đang xử lý.";
            default -> "HomeCare đang kiểm tra an toàn cho người thân của bạn.";
        };
    }
}
