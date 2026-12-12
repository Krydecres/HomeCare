package vn.homecare.payment.entity;

/** Refund approval & execution status (DD-0117, NM-0277). */
public enum RefundStatus {
    PENDING,
    PENDING_SECOND_APPROVAL,
    APPROVED,
    SUCCEEDED,
    FAILED,
    REJECTED
}
