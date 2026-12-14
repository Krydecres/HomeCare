package vn.homecare.payment.entity;

/** Escrow release lifecycle status of an earning line (DD-0113, NM-0277). */
public enum EarningStatus {
    PENDING,
    AVAILABLE,
    DISPUTED,
    PAID_OUT
}
