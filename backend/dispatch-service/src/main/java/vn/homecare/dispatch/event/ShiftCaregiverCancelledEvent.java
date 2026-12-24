package vn.homecare.dispatch.event;

import java.time.Instant;
import java.util.UUID;

/** Consumer view of booking-service shift.caregiver-cancelled (NM-0368). */
public record ShiftCaregiverCancelledEvent(
        UUID bookingId,
        UUID shiftId,
        UUID caregiverAccountId,
        UUID customerAccountId,
        String wardCode,
        Instant startAt,
        boolean emergency,
        boolean lateCancellation,
        String reason,
        UUID backupCaregiverId) {}
