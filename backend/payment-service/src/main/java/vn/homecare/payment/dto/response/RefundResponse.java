package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Automatic or manual refund record response (API-SV11-016, API-SV11-017). */
public record RefundResponse(
        UUID id,
        UUID paymentId,
        UUID bookingId,
        long amountVnd,
        String reason,
        String refundType,
        String status,
        String gatewayRefundRef,
        UUID createdBy,
        UUID approvedBy,
        UUID secondApprovedBy,
        Instant processedAt,
        Instant createdAt) {}
