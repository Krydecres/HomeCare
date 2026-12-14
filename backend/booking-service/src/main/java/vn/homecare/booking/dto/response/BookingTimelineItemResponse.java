package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Timeline entry for booking status history (US-05-007). */
public record BookingTimelineItemResponse(
        UUID id, UUID shiftId, String fromStatus, String toStatus, UUID changedBy, String reason, Instant occurredAt) {}
