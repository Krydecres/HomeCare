package vn.homecare.booking.dto.response;

import java.time.LocalDate;
import java.util.List;

/** Planned shift slots, optional recurrence rule and safety notice for a booking/quote. */
public record ShiftPlanResponse(
        List<PlannedShiftResponse> shifts,
        String rrule,
        LocalDate untilDate,
        boolean hasNightShift,
        String safetyNotice) {}
