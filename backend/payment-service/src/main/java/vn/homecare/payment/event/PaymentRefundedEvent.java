package vn.homecare.payment.event;

import java.time.Instant;
import java.util.UUID;

/** Outbox payload for {@code payment.refunded} (09_Service_Catalog SV11, OQ-045). */
public record PaymentRefundedEvent(
        UUID refundId,
        UUID paymentId,
        UUID bookingId,
        UUID customerAccountId,
        long amount,
        String refundType,
        String reason,
        Instant processedAt) {}
