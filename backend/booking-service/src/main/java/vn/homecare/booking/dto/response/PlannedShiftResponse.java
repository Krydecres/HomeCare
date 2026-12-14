package vn.homecare.booking.dto.response;

import java.time.Instant;

/** Planned shift window previewed inside a quote (US-05-003, US-05-004). */
public record PlannedShiftResponse(Instant startAt, Instant endAt) {}
