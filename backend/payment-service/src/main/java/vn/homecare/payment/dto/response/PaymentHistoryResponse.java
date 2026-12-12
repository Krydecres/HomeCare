package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Customer payment & refund history item (API-SV11-005). */
public record PaymentHistoryResponse(
        UUID id,
        UUID bookingId,
        String gateway,
        String gatewayTxnRef,
        long amountVnd,
        long refundedVnd,
        String status,
        String paymentPurpose,
        Instant paidAt,
        Instant createdAt,
        UUID invoiceId) {}
