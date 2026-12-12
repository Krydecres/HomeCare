package vn.homecare.booking.service;

import java.time.Instant;
import java.util.UUID;

/** Temporary 10-minute caregiver slot hold in Redis (US-05-013). */
public interface SlotHoldService {

    boolean acquireHold(UUID caregiverId, Instant startAt, Instant endAt, UUID bookingId);

    void releaseHold(UUID caregiverId, Instant startAt, Instant endAt);
}
