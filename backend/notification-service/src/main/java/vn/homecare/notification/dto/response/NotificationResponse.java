package vn.homecare.notification.dto.response;

import java.time.Instant;
import java.util.UUID;

/** One entry of the notification center (API-SV12-001), also pushed on /user/queue/notifications. */
public record NotificationResponse(
        UUID id, String type, String title, String body, String deepLink, boolean read, Instant createdAt) {}
