package vn.homecare.carerecord.dto.response;

import java.util.UUID;

/** API-SV10-018: Ngưỡng chỉ số. */
public record VitalThresholdsResponse(
        UUID careRecipientId, String vitalType, Double warnLow, Double warnHigh, Double dangerLow, Double dangerHigh) {}
