package vn.homecare.payment.entity;

/** Payout request lifecycle status (DD-0115, NM-0277). */
public enum PayoutStatus {
    REQUESTED,
    IN_BATCH,
    APPROVED,
    PAID,
    REJECTED
}
