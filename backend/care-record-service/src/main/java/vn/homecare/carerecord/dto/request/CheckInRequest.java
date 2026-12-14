package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV10-006: Check-in GPS + selfie hoặc mã 6 số. */
public record CheckInRequest(
        @NotNull UUID shiftId,
        Double lat,
        Double lng,
        String checkinMethod,
        String faceImageKey,
        String sixDigitCode,
        java.time.Instant deviceTime) {}
