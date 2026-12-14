package vn.homecare.review.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for routing key {@code dispute.resolved} (NM-0097, US-12-005) → triggers refund/release in payment-service. */
public record DisputeResolvedEvent(
        UUID disputeId,
        UUID complaintId,
        UUID shiftId,
        UUID targetCaregiverId,
        String decision,
        long refundAmountVnd,
        UUID resolvedBy,
        Instant resolvedAt) {}
