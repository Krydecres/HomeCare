package vn.homecare.notification.entity;

/** State of one delivery attempt (DD-0125, US-11-007): queued → sent | failed (after 3 tries) | skipped. */
public enum DeliveryStatus {
    QUEUED,
    SENT,
    FAILED,
    SKIPPED
}
