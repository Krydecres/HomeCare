package vn.homecare.report.service.impl;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.report.dto.request.DashboardRequest;
import vn.homecare.report.dto.response.AdminDashboardResponse;
import vn.homecare.report.dto.response.AdminDashboardResponse.DashboardPoint;
import vn.homecare.report.dto.response.AdminDashboardResponse.WardBreakdown;
import vn.homecare.report.entity.MetricCode;
import vn.homecare.report.repository.CaregiverPerformanceRepository;
import vn.homecare.report.repository.DailyMetricRepository;
import vn.homecare.report.service.DashboardService;

@Service
public class DashboardServiceImpl implements DashboardService {

    static final int DEFAULT_DAYS = 30;
    static final int MAX_DAYS = 366;

    private final DailyMetricRepository metrics;
    private final CaregiverPerformanceRepository performances;
    private final Clock clock;

    public DashboardServiceImpl(
            DailyMetricRepository metrics, CaregiverPerformanceRepository performances, Clock clock) {
        this.metrics = metrics;
        this.performances = performances;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardResponse dashboard(DashboardRequest request) {
        LocalDate[] range = range(request.from(), request.to(), clock);
        LocalDate from = range[0];
        LocalDate to = range[1];
        Map<MetricCode, Long> totals = new EnumMap<>(MetricCode.class);
        for (Object[] row : metrics.totals(from, to, request.wardCode(), request.careServiceId())) {
            totals.put((MetricCode) row[0], ((BigDecimal) row[1]).longValue());
        }
        long created = totals.getOrDefault(MetricCode.BOOKINGS_CREATED, 0L);
        long cancelled = totals.getOrDefault(MetricCode.BOOKINGS_CANCELLED, 0L);
        long unfilled = totals.getOrDefault(MetricCode.SHIFTS_UNFILLED, 0L);

        Map<LocalDate, long[]> perDay = new TreeMap<>();
        List<MetricCode> seriesCodes = List.of(
                MetricCode.BOOKINGS_CREATED,
                MetricCode.SHIFTS_COMPLETED,
                MetricCode.REVENUE_VND,
                MetricCode.REFUNDS_VND);
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            perDay.put(d, new long[3]);
        }
        for (Object[] row : metrics.dailySeries(from, to, request.wardCode(), request.careServiceId(), seriesCodes)) {
            long[] values = perDay.get((LocalDate) row[0]);
            long value = ((BigDecimal) row[2]).longValue();
            switch ((MetricCode) row[1]) {
                case BOOKINGS_CREATED -> values[0] += value;
                case SHIFTS_COMPLETED -> values[1] += value;
                case REVENUE_VND -> values[2] += value;
                case REFUNDS_VND -> values[2] -= value;
                default -> {
                    // not part of the series
                }
            }
        }
        List<DashboardPoint> series = perDay.entrySet().stream()
                .map(e -> new DashboardPoint(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2]))
                .toList();

        Map<String, long[]> wards = new TreeMap<>();
        for (Object[] row : metrics.byWard(
                from, to, request.careServiceId(), List.of(MetricCode.BOOKINGS_CREATED, MetricCode.SHIFTS_UNFILLED))) {
            long[] values = wards.computeIfAbsent((String) row[0], k -> new long[3]);
            values[row[1] == MetricCode.BOOKINGS_CREATED ? 0 : 1] += ((BigDecimal) row[2]).longValue();
        }
        for (Object[] row : performances.countActiveByWard()) {
            wards.computeIfAbsent((String) row[0], k -> new long[3])[2] = (Long) row[1];
        }
        List<WardBreakdown> byWard = wards.entrySet().stream()
                .filter(e -> request.wardCode() == null || request.wardCode().equals(e.getKey()))
                .map(e -> new WardBreakdown(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2]))
                .toList();

        return new AdminDashboardResponse(
                from,
                to,
                created,
                totals.getOrDefault(MetricCode.BOOKINGS_CONFIRMED, 0L),
                cancelled,
                totals.getOrDefault(MetricCode.SHIFTS_COMPLETED, 0L),
                unfilled,
                ratio(cancelled, created),
                created == 0 ? 1 : Math.max(0, 1 - ratio(unfilled, created)),
                totals.getOrDefault(MetricCode.REVENUE_VND, 0L) - totals.getOrDefault(MetricCode.REFUNDS_VND, 0L),
                totals.getOrDefault(MetricCode.SOS_RAISED, 0L),
                totals.getOrDefault(MetricCode.ACCOUNTS_REGISTERED, 0L),
                performances.countActive(request.wardCode()),
                series,
                byWard,
                Instant.now(clock));
    }

    /** Default: the last 30 days up to today (Viet Nam). More than 366 days or from > to → 400 REPORT_RANGE_INVALID. */
    static LocalDate[] range(LocalDate from, LocalDate to, Clock clock) {
        LocalDate end = to != null ? to : LocalDate.now(clock.withZone(ReportProjectionServiceImpl.VIETNAM));
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_DAYS - 1L);
        if (start.isAfter(end) || ChronoUnit.DAYS.between(start, end) >= MAX_DAYS) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "REPORT_RANGE_INVALID", "Khoảng thời gian không hợp lệ (tối đa 366 ngày).");
        }
        return new LocalDate[] {start, end};
    }

    static double ratio(long part, long whole) {
        return whole == 0 ? 0 : Math.round((double) part / whole * 1000) / 1000.0;
    }
}
