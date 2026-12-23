package vn.homecare.dispatch.dto.response;

import java.time.Instant;
import java.util.UUID;

public record DispatchRequestResponse(
        UUID id,
        UUID shiftId,
        UUID bookingId,
        String status,
        int radiusKm,
        int attempt,
        boolean urgent,
        Instant startAt,
        Instant endAt,
        UUID selectedCaregiverId) {}
