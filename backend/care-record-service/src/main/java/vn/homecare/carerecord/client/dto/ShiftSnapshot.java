package vn.homecare.carerecord.client.dto;

import java.time.Instant;
import java.util.UUID;

/** Local mirror of booking-service {@code InternalShiftResponse} (API-SV08-016).
 * Returned by {@code GET /internal/v1/shifts/{id}} with {@code ROLE_SYSTEM}. */
public record ShiftSnapshot(
        UUID id,
        UUID bookingId,
        UUID careRecipientId,
        UUID caregiverId,
        String status,
        Instant startAt,
        Instant endAt,
        UUID caregiverAccountId) {
    public ShiftSnapshot(
            UUID id,
            UUID bookingId,
            UUID careRecipientId,
            UUID caregiverId,
            String status,
            Instant startAt,
            Instant endAt) {
        this(id, bookingId, careRecipientId, caregiverId, status, startAt, endAt, null);
    }
}
