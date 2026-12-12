package vn.homecare.payment.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Outbox payload for {@code payout.completed} (09_Service_Catalog SV11, US-10-006). */
public record PayoutCompletedEvent(
        UUID batchId,
        String batchCode,
        long totalAmountVnd,
        int payoutCount,
        String externalBatchRef,
        List<UUID> walletIds,
        Instant paidAt) {}
