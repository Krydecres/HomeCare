package vn.homecare.notification.entity;

/**
 * Kinds of notification (NM-0284), one per business fact. {@link #mandatory} ones (SOS and safety) can never be turned
 * off by the user (US-11-001); {@link #critical} ones also fall back to SMS/e-mail when push is not available.
 */
public enum NotificationType {
    BOOKING_CREATED(false, false),
    BOOKING_MATCHED(false, false),
    RECURRING_BACKUP_PROPOSED(false, false),
    RECURRING_PRIMARY_LEFT(false, true),
    REPLACEMENT_SEARCH_STARTED(false, false),
    COMPENSATION_VOUCHER(false, false),
    REPLACEMENT_UNFILLED(false, true),
    BOOKING_NO_MATCH(false, true),
    BOOKING_CANCELLED(false, false),
    SHIFT_OFFER(false, true),
    MANUAL_DISPATCH(false, false),
    CAREGIVER_ON_THE_WAY(false, false),
    CHECKED_IN(false, false),
    CHECKED_OUT(false, false),
    CARE_REPORT_READY(false, false),
    VITAL_ALERT(true, true),
    PAYMENT_SUCCEEDED(false, false),
    PAYMENT_FAILED(false, false),
    PAYMENT_REFUNDED(false, false),
    SOS(true, true),
    NO_SHOW(true, true),
    WELFARE_CHECK(true, true),
    PROFILE_APPROVED(false, false),
    PROFILE_REVIEW_UPDATE(false, false),
    DOCUMENT_RENEWAL_DUE(false, false),
    NEW_MESSAGE(false, false),
    NEW_LOGIN(true, false),
    PASSWORD_CHANGED(true, false),
    ACCOUNT_LOCKED(true, false),
    WELCOME(false, false),
    BROADCAST(false, false);

    private final boolean mandatory;
    private final boolean critical;

    NotificationType(boolean mandatory, boolean critical) {
        this.mandatory = mandatory;
        this.critical = critical;
    }

    /** SOS / safety / account security: always delivered, the preference switch is locked on. */
    public boolean mandatory() {
        return mandatory;
    }

    /** Must reach the person: SMS (and e-mail) fallback in addition to push (US-11-001, US-11-007). */
    public boolean critical() {
        return critical;
    }
}
