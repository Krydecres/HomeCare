package vn.homecare.booking.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for {@code shift.reminder-due} emitted at 24h and 2h before shift start (US-05-012). */
public record ShiftReminderDueEvent(
        UUID shiftId,
        String shiftCode,
        UUID bookingId,
        UUID customerAccountId,
        UUID caregiverAccountId,
        UUID careRecipientId,
        Instant startAt,
        String reminderType) {}
