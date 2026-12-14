package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV10-018: Ngưỡng chỉ số riêng. */
public record UpdateVitalThresholdsRequest(
        @NotNull UUID careRecipientId,
        @NotNull String vitalType,
        Double warnLow,
        Double warnHigh,
        Double dangerLow,
        Double dangerHigh) {}
