package vn.homecare.booking.service.impl;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.homecare.booking.config.BookingProperties;
import vn.homecare.booking.dto.response.PlannedShiftResponse;
import vn.homecare.booking.dto.response.ShiftPlanResponse;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.service.ShiftPlanningService;
import vn.homecare.common.exception.BusinessException;

/**
 * Expands ONE_TIME / URGENT / RECURRING / LONG_TERM / HOSPITAL_SITTING requests into bounded <=12h shifts
 * (US-05-001, US-05-003, US-05-004, US-05-005, US-05-016, OQ-014, OQ-034).
 */
@Service
public class ShiftPlanningServiceImpl implements ShiftPlanningService {

    public static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int MAX_RECURRENCE_WEEKS = 12;
    private static final int MAX_LONG_TERM_DAYS = 30;
    private static final int MAX_PLANNED_SHIFTS = 60;

    private final BookingProperties properties;
    private final Clock clock;

    public ShiftPlanningServiceImpl(BookingProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public ShiftPlanResponse planShifts(
            BookingType bookingType, Instant startAt, Instant endAt, List<String> recurrenceDays, LocalDate untilDate) {
        Instant now = Instant.now(clock);
        if (!endAt.isAfter(startAt)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "Thời gian kết thúc phải sau thời gian bắt đầu.");
        }
        if (!startAt.isAfter(now)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "START_TIME_IN_PAST", "Thời gian bắt đầu phải ở tương lai.");
        }
        if (startAt.isAfter(now.plus(properties.maxAdvanceDays(), ChronoUnit.DAYS))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "BOOKING_TOO_FAR_AHEAD",
                    "Chỉ được đặt lịch trước tối đa " + properties.maxAdvanceDays() + " ngày.");
        }

        return switch (bookingType) {
            case ONE_TIME -> planSingleShift(now, startAt, endAt, false, null);
            case URGENT -> planSingleShift(now, startAt, endAt, true, "Nếu người bệnh đang nguy kịch, gọi 115.");
            case RECURRING -> planRecurring(now, startAt, endAt, recurrenceDays, untilDate);
            case LONG_TERM -> planMultiShiftRange(now, startAt, endAt, untilDate, null);
            case HOSPITAL_SITTING ->
                planMultiShiftRange(
                        now,
                        startAt,
                        endAt,
                        untilDate,
                        "Người trông bệnh không thay thế điều dưỡng/bác sĩ của bệnh viện.");
        };
    }

    private ShiftPlanResponse planSingleShift(
            Instant now, Instant startAt, Instant endAt, boolean urgent, String safetyNotice) {
        long durationMinutes = Duration.between(startAt, endAt).toMinutes();
        if (durationMinutes > properties.maxShiftHours() * 60L) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SHIFT_DURATION_EXCEEDED",
                    "Mỗi ca chăm sóc tối đa " + properties.maxShiftHours() + " giờ.");
        }
        Instant minRegularStart = now.plus(properties.minLeadTimeHours(), ChronoUnit.HOURS);
        if (!urgent && startAt.isBefore(minRegularStart)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "LEAD_TIME_TOO_SHORT",
                    "Đặt ca thường cần trước tối thiểu " + properties.minLeadTimeHours()
                            + " giờ; vui lòng chọn đặt gấp.");
        }
        if (urgent && startAt.isAfter(minRegularStart)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "URGENT_WINDOW_EXCEEDED",
                    "Đặt gấp chỉ áp dụng cho ca bắt đầu trong vòng " + properties.minLeadTimeHours() + " giờ tới.");
        }
        PlannedShiftResponse slot = new PlannedShiftResponse(startAt, endAt);
        return new ShiftPlanResponse(List.of(slot), null, null, spansNightHours(startAt, endAt), safetyNotice);
    }

    private ShiftPlanResponse planRecurring(
            Instant now, Instant startAt, Instant endAt, List<String> recurrenceDays, LocalDate untilDate) {
        Duration shiftDuration = Duration.between(startAt, endAt);
        if (shiftDuration.toMinutes() > properties.maxShiftHours() * 60L) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SHIFT_DURATION_EXCEEDED",
                    "Mỗi ca trong lịch định kỳ tối đa " + properties.maxShiftHours() + " giờ.");
        }
        if (startAt.isBefore(now.plus(properties.minLeadTimeHours(), ChronoUnit.HOURS))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "LEAD_TIME_TOO_SHORT",
                    "Lịch định kỳ cần đặt trước tối thiểu " + properties.minLeadTimeHours() + " giờ.");
        }

        ZonedDateTime startZdt = startAt.atZone(VN_ZONE);
        LocalDate startDate = startZdt.toLocalDate();
        LocalDate effectiveUntil =
                untilDate != null ? untilDate : startDate.plusWeeks(4).minusDays(1);
        if (effectiveUntil.isBefore(startDate)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "Ngày kết thúc lặp lại phải sau ngày bắt đầu.");
        }
        if (effectiveUntil.isAfter(startDate.plusWeeks(MAX_RECURRENCE_WEEKS))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "RECURRENCE_TOO_LONG",
                    "Lịch định kỳ tối đa " + MAX_RECURRENCE_WEEKS + " tuần.");
        }

        Set<DayOfWeek> targetDays = parseDays(recurrenceDays, startZdt.getDayOfWeek());
        List<PlannedShiftResponse> slots = new ArrayList<>();
        LocalTime startLocalTime = startZdt.toLocalTime();
        for (LocalDate day = startDate; !day.isAfter(effectiveUntil); day = day.plusDays(1)) {
            if (!targetDays.contains(day.getDayOfWeek())) {
                continue;
            }
            Instant s = ZonedDateTime.of(day, startLocalTime, VN_ZONE).toInstant();
            if (!s.isAfter(now)) {
                continue;
            }
            Instant e = s.plus(shiftDuration);
            slots.add(new PlannedShiftResponse(s, e));
            if (slots.size() > MAX_PLANNED_SHIFTS) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "TOO_MANY_SHIFTS",
                        "Mỗi đơn định kỳ tối đa " + MAX_PLANNED_SHIFTS + " ca.");
            }
        }
        if (slots.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "NO_MATCHING_RECURRENCE_SLOTS",
                    "Không có ca nào phù hợp với các ngày đã chọn.");
        }

        String byDay = targetDays.stream()
                .sorted(Comparator.comparingInt(DayOfWeek::getValue))
                .map(ShiftPlanningServiceImpl::toRfcDay)
                .collect(Collectors.joining(","));
        String rrule = "FREQ=WEEKLY;BYDAY=" + byDay;
        boolean hasNight = slots.stream().anyMatch(s -> spansNightHours(s.startAt(), s.endAt()));
        return new ShiftPlanResponse(slots, rrule, effectiveUntil, hasNight, null);
    }

    private ShiftPlanResponse planMultiShiftRange(
            Instant now, Instant startAt, Instant endAt, LocalDate untilDate, String safetyNotice) {
        ZonedDateTime endZdt = endAt.atZone(VN_ZONE);
        Instant effectiveEnd = untilDate != null
                ? ZonedDateTime.of(untilDate, endZdt.toLocalTime(), VN_ZONE).toInstant()
                : endAt;
        if (!effectiveEnd.isAfter(startAt)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "Thời gian kết thúc đợt phải sau bắt đầu.");
        }
        long totalHours = Duration.between(startAt, effectiveEnd).toHours();
        if (totalHours > MAX_LONG_TERM_DAYS * 24L) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "DURATION_EXCEEDED",
                    "Đặt dài ngày tối đa " + MAX_LONG_TERM_DAYS + " ngày một đợt.");
        }
        // HOSPITAL_SITTING may start urgently (< 4h) while LONG_TERM uses normal lead time if single shift
        if (safetyNotice == null && startAt.isBefore(now.plus(properties.minLeadTimeHours(), ChronoUnit.HOURS))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "LEAD_TIME_TOO_SHORT",
                    "Đặt dài ngày cần đặt trước tối thiểu " + properties.minLeadTimeHours() + " giờ.");
        }

        Duration maxChunk = Duration.ofHours(properties.maxShiftHours());
        List<PlannedShiftResponse> slots = new ArrayList<>();
        Instant cursor = startAt;
        while (cursor.isBefore(effectiveEnd)) {
            Instant chunkEnd = cursor.plus(maxChunk);
            if (chunkEnd.isAfter(effectiveEnd)) {
                chunkEnd = effectiveEnd;
            }
            slots.add(new PlannedShiftResponse(cursor, chunkEnd));
            cursor = chunkEnd;
            if (slots.size() > MAX_PLANNED_SHIFTS) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "TOO_MANY_SHIFTS",
                        "Mỗi đợt tối đa " + MAX_PLANNED_SHIFTS + " ca.");
            }
        }
        boolean hasNight = slots.stream().anyMatch(s -> spansNightHours(s.startAt(), s.endAt()));
        return new ShiftPlanResponse(slots, null, untilDate, hasNight, safetyNotice);
    }

    private static Set<DayOfWeek> parseDays(List<String> recurrenceDays, DayOfWeek fallback) {
        if (recurrenceDays == null || recurrenceDays.isEmpty()) {
            return Set.of(fallback);
        }
        Set<DayOfWeek> days = new LinkedHashSet<>();
        for (String raw : recurrenceDays) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            days.add(parseDayOfWeek(raw.trim().toUpperCase(Locale.ROOT)));
        }
        return days.isEmpty() ? Set.of(fallback) : days;
    }

    private static DayOfWeek parseDayOfWeek(String token) {
        return switch (token) {
            case "MO", "MON", "MONDAY" -> DayOfWeek.MONDAY;
            case "TU", "TUE", "TUESDAY" -> DayOfWeek.TUESDAY;
            case "WE", "WED", "WEDNESDAY" -> DayOfWeek.WEDNESDAY;
            case "TH", "THU", "THURSDAY" -> DayOfWeek.THURSDAY;
            case "FR", "FRI", "FRIDAY" -> DayOfWeek.FRIDAY;
            case "SA", "SAT", "SATURDAY" -> DayOfWeek.SATURDAY;
            case "SU", "SUN", "SUNDAY" -> DayOfWeek.SUNDAY;
            default ->
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST, "INVALID_RECURRENCE_DAY", "Ngày trong tuần không hợp lệ: " + token);
        };
    }

    private static String toRfcDay(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> "MO";
            case TUESDAY -> "TU";
            case WEDNESDAY -> "WE";
            case THURSDAY -> "TH";
            case FRIDAY -> "FR";
            case SATURDAY -> "SA";
            case SUNDAY -> "SU";
        };
    }

    static boolean spansNightHours(Instant startAt, Instant endAt) {
        Instant probe = startAt;
        while (probe.isBefore(endAt)) {
            int hour = probe.atZone(VN_ZONE).getHour();
            if (hour >= 22 || hour < 6) {
                return true;
            }
            probe = probe.plus(1, ChronoUnit.HOURS);
        }
        int endHour = endAt.minusSeconds(1).atZone(VN_ZONE).getHour();
        return endHour >= 22 || endHour < 6;
    }
}
