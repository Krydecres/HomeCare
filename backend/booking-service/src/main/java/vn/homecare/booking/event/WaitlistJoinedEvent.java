package vn.homecare.booking.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for {@code waitlist.joined} (US-05-006, US-13-002 unmet demand analytics). */
public record WaitlistJoinedEvent(
        UUID waitlistEntryId,
        UUID customerAccountId,
        UUID careRecipientId,
        UUID careServiceId,
        String wardCode,
        Instant desiredFrom,
        Instant desiredTo,
        boolean relaxGenderPreference,
        boolean acceptNewCaregiver) {}
