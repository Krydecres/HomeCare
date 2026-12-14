package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** Payout withdrawal request for caregiver or partner hospital wallet (DD-0115, US-10-006, US-10-015). */
@Entity
@Table(name = "payouts")
@Getter
public class Payout extends BaseEntity {

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(name = "amount_vnd", nullable = false)
    private long amountVnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PayoutStatus status;

    @Column(name = "batch_id")
    private UUID batchId;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    protected Payout() {}

    public Payout(UUID id, UUID walletId, long amountVnd, Instant requestedAt) {
        super(id);
        this.walletId = walletId;
        this.amountVnd = amountVnd;
        this.status = PayoutStatus.REQUESTED;
        this.requestedAt = requestedAt;
    }

    public void assignToBatch(UUID batchId) {
        this.batchId = batchId;
        this.status = PayoutStatus.IN_BATCH;
    }

    public void markApproved() {
        this.status = PayoutStatus.APPROVED;
    }

    public void markPaid() {
        this.status = PayoutStatus.PAID;
    }

    public void markRejected(String reason) {
        this.status = PayoutStatus.REJECTED;
        this.rejectionReason = reason;
    }
}
