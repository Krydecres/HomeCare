package vn.homecare.booking.entity;

/** Lifecycle statuses of an individual shift (NM-0120, UI-41, US-05-007). */
public enum ShiftStatus {
    SCHEDULED,
    ASSIGNED,
    EN_ROUTE,
    CHECKED_IN,
    CHECKED_OUT,
    COMPLETED,
    CANCELLED,
    NO_SHOW,
    REPLACED
}
