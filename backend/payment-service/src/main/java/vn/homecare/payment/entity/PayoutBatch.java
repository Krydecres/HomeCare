package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import vn.homecare.common.security.EncryptedStringConverter;

/** Accountant payout batch with four-eyes / dual-approval control (DD-0116, US-10-006, R-35). */
@Entity
@Table(name = "payout_batches")
@Getter
public class PayoutBatch extends BaseEntity {

    @Column(name = "batch_code", nullable = false, unique = true, length = 20)
    private String batchCode;

    @Column(name = "total_amount_vnd", nullable = false)
    private long totalAmountVnd;

    @Column(name = "payout_count", nullable = false)
    private int payoutCount;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "second_approved_by")
    private UUID secondApprovedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PayoutBatchStatus status;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "transfer_file_key_enc")
    private String transferFileKey;

    @Column(name = "external_batch_ref", length = 64)
    private String externalBatchRef;

    @Column(name = "paid_at")
    private Instant paidAt;

    protected PayoutBatch() {}

    public PayoutBatch(
            UUID id, String batchCode, long totalAmountVnd, int payoutCount, UUID createdBy, String transferFileKey) {
        super(id);
        this.batchCode = batchCode;
        this.totalAmountVnd = totalAmountVnd;
        this.payoutCount = payoutCount;
        this.createdBy = createdBy;
        this.status = PayoutBatchStatus.CREATED;
        this.transferFileKey = transferFileKey;
    }

    public void recordFirstApproval(UUID approverId, boolean needsSecondApproval) {
        this.approvedBy = approverId;
        this.status = needsSecondApproval ? PayoutBatchStatus.PENDING_SECOND_APPROVAL : PayoutBatchStatus.APPROVED;
    }

    public void recordSecondApproval(UUID secondApproverId) {
        this.secondApprovedBy = secondApproverId;
        this.status = PayoutBatchStatus.APPROVED;
    }

    public void markPaid(String externalBatchRef, Instant paidAt) {
        this.externalBatchRef = externalBatchRef;
        this.paidAt = paidAt;
        this.status = PayoutBatchStatus.PAID;
    }
}
