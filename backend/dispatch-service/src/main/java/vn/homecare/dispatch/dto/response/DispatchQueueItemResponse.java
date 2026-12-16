package vn.homecare.dispatch.dto.response;

import java.time.Instant;
import java.util.UUID;

public record DispatchQueueItemResponse(
        UUID shiftId,
        UUID bookingId,
        String serviceCode,
        Instant startAt,
        Instant endAt,
        boolean urgent,
        String status,
        int radiusKm,
        int attempt,
        long candidateCount) {}
