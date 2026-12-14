package vn.homecare.notification.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Properties {@code homecare.notification.*} (application.yml). Secrets come from env only (R-17).
 *
 * @param webUrl origin of the React web, used in links and as allowed WebSocket origin
 * @param mailFrom sender of transactional e-mails (US-11-002)
 * @param smsMode only {@code log} (mock) in the school project (OQ-043)
 * @param hotline dispatcher hotline for masked calls and emergency links
 */
@ConfigurationProperties("homecare.notification")
public record NotificationProperties(
        String webUrl,
        String mailFrom,
        String smsMode,
        String hotline,
        Vapid vapid,
        Chat chat,
        BroadcastLimits broadcast,
        Duration emergencyLinkValidity) {

    /** VAPID keys (base64url) – empty = generated once and stored encrypted. */
    public record Vapid(String publicKey, String privateKey, String subject) {}

    /** US-11-003/004: chat stays open {@code openAfterShift} after the end; calls allowed ± {@code callWindow}. */
    public record Chat(Duration openAfterShift, Duration callWindow, String attachmentBucket) {}

    /** US-13-007 anti-spam limits. */
    public record BroadcastLimits(int maxPerDay, int maxPerRecipientPerWeek) {}
}
