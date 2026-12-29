package vn.homecare.booking.service;

import java.time.Instant;
import java.util.UUID;

public interface DispatchAvailabilityService {
    int availableCount(UUID shiftId, Instant startAt, Instant endAt);
}
