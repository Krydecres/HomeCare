package vn.homecare.dispatch.service;

import java.time.Instant;
import java.util.UUID;

public interface WorkLimitService {
    void assertEligible(UUID caregiverId, Instant startAt, Instant endAt);

    boolean isEligible(UUID caregiverId, Instant startAt, Instant endAt);

    void reserve(UUID caregiverId, UUID shiftId, Instant startAt, Instant endAt);

    void release(UUID shiftId);
}
