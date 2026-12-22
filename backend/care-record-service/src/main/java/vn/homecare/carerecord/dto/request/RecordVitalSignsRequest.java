package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** API-SV10-009: Ghi chỉ số sinh tồn. */
public record RecordVitalSignsRequest(
        @NotNull UUID visitId,
        @NotNull String vitalType,
        @NotNull String value,
        @NotNull String unit,
        Instant measuredAt) {}
