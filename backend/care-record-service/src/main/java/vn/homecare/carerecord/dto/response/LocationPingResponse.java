package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Vị trí ping cho live tracking. */
public record LocationPingResponse(
        UUID id, UUID shiftId, UUID caregiverId, Double lat, Double lng, Instant recordedAt) {}
