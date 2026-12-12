package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Payout withdrawal request summary (API-SV11-011, API-SV11-012). */
public record PayoutResponse(
        UUID id,
        UUID walletId,
        long amountVnd,
        String status,
        UUID batchId,
        Instant requestedAt,
        String rejectionReason) {}
