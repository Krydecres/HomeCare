package vn.homecare.booking.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for {@code shift.caregiver-cancelled} (US-06-010, API-SV08-012). */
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
