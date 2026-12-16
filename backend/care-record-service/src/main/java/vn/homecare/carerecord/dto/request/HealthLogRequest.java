package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** API-SV10-015: Nhật ký sức khỏe dài hạn. */
public record HealthLogRequest(
        @NotNull UUID careRecipientId,
        String vitalType,
        Instant fromAt,
        Instant toAt,
        Integer page,
        Integer pageSize) {}
