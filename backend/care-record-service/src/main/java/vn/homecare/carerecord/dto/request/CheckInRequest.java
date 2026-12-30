package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

/** API-SV10-006: Check-in GPS + selfie hoặc mã 6 số. */
public record CheckInRequest(
        @NotNull UUID shiftId,
        Double lat,
        Double lng,

        @NotNull @Pattern(regexp = "GPS_FACE|CODE|GEOFENCE_HOSPITAL")
        String checkinMethod,

        String faceImageKey,
        String sixDigitCode,
        @NotNull java.time.Instant deviceTime) {}
