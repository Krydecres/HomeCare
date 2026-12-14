package vn.homecare.review.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for routing key {@code dispute.opened} (NM-0096, US-12-004) → holds related shift payout in payment-service. */
public record DisputeOpenedEvent(
        UUID complaintId,
        UUID shiftId,
        UUID complainantAccountId,
        UUID targetCaregiverId,
        String category,
        String priority,
        Instant openedAt) {}
