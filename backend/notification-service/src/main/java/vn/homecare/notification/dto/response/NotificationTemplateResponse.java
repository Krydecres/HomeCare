package vn.homecare.notification.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV12-007/008 (US-11-005). {@code previewTitle/previewBody} are set only for a preview. */
public record NotificationTemplateResponse(
        UUID id,
        String templateCode,
        String channel,
        String language,
        String titleTemplate,
        String bodyTemplate,
        int templateVersion,
        Instant createdAt,
        String previewTitle,
        String previewBody) {}
