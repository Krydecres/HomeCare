package vn.homecare.payment.event;

import java.util.UUID;

/** Outbox payload for {@code payment.failed} (09_Service_Catalog SV11, OQ-045). */
public record PaymentFailedEvent(
        UUID paymentId, UUID bookingId, UUID customerAccountId, long amount, String gateway, String reason) {}
