package vn.homecare.payment.entity;

/** Lifecycle status of a payment transaction (DD-0109, NM-0277). */
public enum PaymentStatus {
    PENDING,
    SUCCEEDED,
    FAILED,
    REFUNDED,
    PARTIALLY_REFUNDED
}
