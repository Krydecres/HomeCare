package vn.homecare.payment.entity;

/** Lifecycle status of an accounting payout batch (DD-0116). */
public enum PayoutBatchStatus {
    CREATED,
    PENDING_SECOND_APPROVAL,
    APPROVED,
    PAID,
    REJECTED
}
