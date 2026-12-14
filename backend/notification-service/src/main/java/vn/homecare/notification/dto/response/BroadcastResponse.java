package vn.homecare.notification.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV12-009/015 (US-13-007). {@code id} is null for a preview (nothing saved). */
public record BroadcastResponse(
        UUID id,
        String title,
        String status,
        Instant scheduledAt,
        Instant sentAt,
        int recipientCount,
        int sentCount,
        boolean previewOnly) {}
