package vn.homecare.booking.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import vn.homecare.booking.dto.response.ShiftPlanResponse;
import vn.homecare.booking.entity.BookingType;

/** Expands ONE_TIME / URGENT / RECURRING / LONG_TERM / HOSPITAL_SITTING requests into bounded shifts <= 12h. */
public interface ShiftPlanningService {

    ShiftPlanResponse planShifts(
            BookingType bookingType, Instant startAt, Instant endAt, List<String> recurrenceDays, LocalDate untilDate);
}
