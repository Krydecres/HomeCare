package vn.homecare.payment.event;

import java.time.Instant;
import java.util.UUID;

/** Outbox payload for {@code payment.succeeded} (09_Service_Catalog SV11, OQ-045). */
public record PaymentSucceededEvent(
        UUID paymentId,
        UUID bookingId,
        UUID customerAccountId,
        long amount,
        String gateway,
        String gatewayTxnRef,
        String purpose,
        Instant paidAt) {}
