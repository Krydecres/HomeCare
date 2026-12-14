package vn.homecare.report.entity;

import java.time.LocalTime;

/** Time slot of a shift in the staffing-gap report (US-13-002), by Viet Nam local start time. */
public enum TimeSlot {
    /** 06:00 – 11:59 */
    MORNING,
    /** 12:00 – 17:59 */
    AFTERNOON,
    /** 18:00 – 21:59 */
    EVENING,
    /** 22:00 – 05:59 */
    NIGHT;

    public static TimeSlot of(LocalTime localStart) {
        int hour = localStart.getHour();
        if (hour >= 6 && hour < 12) {
            return MORNING;
        }
        if (hour >= 12 && hour < 18) {
            return AFTERNOON;
        }
        if (hour >= 18 && hour < 22) {
            return EVENING;
        }
        return NIGHT;
    }
}
