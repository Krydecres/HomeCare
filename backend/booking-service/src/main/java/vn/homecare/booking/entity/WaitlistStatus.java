package vn.homecare.booking.entity;

/** Status of a waitlist entry when no caregiver is available (NM-0250, DD-0087). */
public enum WaitlistStatus {
    WAITING,
    OFFERED,
    EXPIRED,
    CANCELLED
}
