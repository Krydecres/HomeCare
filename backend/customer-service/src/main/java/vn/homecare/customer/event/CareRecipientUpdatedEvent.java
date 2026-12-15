package vn.homecare.customer.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for routing key {@code care-recipient.updated} (NM-0067, US-02-002, US-02-012). */
public record CareRecipientUpdatedEvent(
        UUID careRecipientId,
        UUID customerAccountId,
        String wardCode,
        String changeType,
        boolean livesAlone,
        String dependencyLevel,
        Instant updatedAt) {}
