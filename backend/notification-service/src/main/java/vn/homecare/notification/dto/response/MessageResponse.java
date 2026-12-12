package vn.homecare.notification.dto.response;

import java.time.Instant;
import java.util.UUID;

/**
 * One chat message (API-SV12-004/005). {@code attachmentUrl} is a presigned link valid 5 minutes; {@code masked} shows
 * the "không giao dịch ngoài nền tảng" warning.
 */
public record MessageResponse(
        UUID id,
        UUID shiftId,
        UUID senderAccountId,
        boolean mine,
        String content,
        boolean masked,
        String attachmentUrl,
        Instant createdAt) {}
