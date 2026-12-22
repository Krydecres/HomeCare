package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** API-SV10-005: Gửi vị trí khi đang tới. */
public record LocationPingRequest(@NotNull UUID shiftId, Double lat, Double lng, Instant recordedAt) {}
