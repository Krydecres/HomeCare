package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** Automatic or manual refund record with optional dual-approval (DD-0117, US-10-002, US-10-009). */
@Entity
@Table(name = "refunds")
@Getter
public class Refund extends BaseEntity {

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "amount_vnd", nullable = false)
    private long amountVnd;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "refund_type", nullable = false, length = 10)
    private RefundType refundType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RefundStatus status;

    @Column(name = "gateway_refund_ref", length = 64)
    private String gatewayRefundRef;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "second_approved_by")
    private UUID secondApprovedBy;

    @Column(name = "processed_at")
    private Instant processedAt;

    protected Refund() {}

    public Refund(
            UUID id,
            UUID paymentId,
            UUID bookingId,
            long amountVnd,
            String reason,
            RefundType refundType,
            RefundStatus initialStatus,
            UUID createdBy) {
        super(id);
        this.paymentId = paymentId;
        this.bookingId = bookingId;
        this.amountVnd = amountVnd;
        this.reason = reason;
        this.refundType = refundType;
        this.status = initialStatus;
        this.createdBy = createdBy;
    }

    public void approveFirst(UUID approverId, boolean needsSecond) {
        this.approvedBy = approverId;
        this.status = needsSecond ? RefundStatus.PENDING_SECOND_APPROVAL : RefundStatus.APPROVED;
    }

    public void approveSecond(UUID secondApproverId) {
        this.secondApprovedBy = secondApproverId;
        this.status = RefundStatus.APPROVED;
    }

    public void markSucceeded(String gatewayRefundRef, Instant processedAt) {
        this.gatewayRefundRef = gatewayRefundRef;
        this.processedAt = processedAt;
        this.status = RefundStatus.SUCCEEDED;
    }

    public void markFailed(Instant processedAt) {
        this.processedAt = processedAt;
        this.status = RefundStatus.FAILED;
    }
}
