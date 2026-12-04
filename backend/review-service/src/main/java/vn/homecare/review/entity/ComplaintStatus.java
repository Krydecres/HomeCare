package vn.homecare.review.entity;

/** Complaint lifecycle status matching UI-43 (DD-0130, NM-0288). */
public enum ComplaintStatus {
    OPEN,
    AWAITING_RESPONSE,
    IN_DISPUTE,
    RESOLVED,
    REJECTED
}
