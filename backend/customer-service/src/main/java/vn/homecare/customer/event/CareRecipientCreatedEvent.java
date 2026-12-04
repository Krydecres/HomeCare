package vn.homecare.customer.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload for routing key {@code care-recipient.created} (NM-0066, NM-0311, US-02-001). Includes
 * {@code customerAccountId} and {@code wardCode} expected by C1 broadcast/report consumers.
 */
public record CareRecipientCreatedEvent(
        UUID careRecipientId,
        UUID customerAccountId,
        String wardCode,
        String recipientType,
        boolean livesAlone,
        String dependencyLevel,
        Instant createdAt) {}
