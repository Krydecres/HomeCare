package vn.homecare.booking.entity;

/** Lifecycle statuses of a booking (NM-0119, UI-40, US-05-007). */
public enum BookingStatus {
    PENDING_PAYMENT,
    SEARCHING,
    CONFIRMED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    NO_MATCH
}
