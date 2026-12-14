package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Accountant disbursement batch summary with four-eyes approval fields (API-SV11-013..015). */
public record PayoutBatchResponse(
        UUID id,
        String batchCode,
        long totalAmountVnd,
        int payoutCount,
        UUID createdBy,
        UUID approvedBy,
        UUID secondApprovedBy,
        String status,
        String transferFileKey,
        String externalBatchRef,
        Instant paidAt,
        Instant createdAt) {}
