package vn.homecare.carerecord.entity;

/** Visit lifecycle status (DD-0097). */
public enum VisitStatus {
    SCHEDULED,
    EN_ROUTE,
    CHECKED_IN,
    CHECKED_OUT,
    COMPLETED,
    CANCELLED,
    NO_SHOW
}
