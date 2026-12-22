package vn.homecare.incident.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV14-008: Kiểm tra an toàn. */
public record WelfareCheckResponse(
        UUID id,
        UUID careRecipientId,
        String reason,
        String status,
        UUID assigneeId,
        String resultNote,
        Instant createdAt) {}
