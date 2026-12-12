package vn.homecare.report.entity;

/** Counters kept in {@code daily_metrics} (DD-0139). Each one is fed by one event of 09_Service_Catalog. */
public enum MetricCode {
    /** booking.created */
    BOOKINGS_CREATED,
    /** booking.confirmed */
    BOOKINGS_CONFIRMED,
    /** booking.cancelled */
    BOOKINGS_CANCELLED,
    /** shift.completed */
    SHIFTS_COMPLETED,
    /** dispatch.no-match */
    SHIFTS_UNFILLED,
    /** payment.succeeded (VND) */
    REVENUE_VND,
    /** payment.refunded (VND) */
    REFUNDS_VND,
    /** incident.sos-raised */
    SOS_RAISED,
    /** account.registered */
    ACCOUNTS_REGISTERED,
    /** caregiver.verified (+1) / caregiver.suspended (−1) */
    ACTIVE_CAREGIVERS_DELTA,
    /** review.submitted */
    REVIEWS_SUBMITTED
}
