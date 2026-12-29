package vn.homecare.caregiver.event;

import java.time.Instant;
import java.util.UUID;

/** Consumer view of booking-service's shift.caregiver-cancelled payload (NM-0368). */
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
        UUID backupCaregiverId,
        String evidenceKey) {}
