package vn.homecare.report.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.report.dto.request.StaffingGapReportRequest;
import vn.homecare.report.dto.response.StaffingGapReportResponse;
import vn.homecare.report.dto.response.StaffingGapReportResponse.GapHeatCell;
import vn.homecare.report.dto.response.StaffingGapReportResponse.GapRow;
import vn.homecare.report.dto.response.StaffingGapReportResponse.GapSuggestion;
import vn.homecare.report.entity.StaffingGap;
import vn.homecare.report.repository.CaregiverPerformanceRepository;
import vn.homecare.report.repository.StaffingGapRepository;
import vn.homecare.report.service.StaffingGapService;

@Service
public class StaffingGapServiceImpl implements StaffingGapService {

    static final String RAISE_HARD_SHIFT_BONUS = "RAISE_HARD_SHIFT_BONUS";
    static final String BROADCAST_RECRUITMENT = "BROADCAST_RECRUITMENT";

    private final StaffingGapRepository gaps;
    private final CaregiverPerformanceRepository performances;
    private final Clock clock;
    private final double alertRate;

    public StaffingGapServiceImpl(
            StaffingGapRepository gaps,
            CaregiverPerformanceRepository performances,
            Clock clock,
            @Value("${homecare.report.gap-alert-rate:0.2}") double alertRate) {
        this.gaps = gaps;
        this.performances = performances;
        this.clock = clock;
        this.alertRate = alertRate;
    }

    @Override
    @Transactional(readOnly = true)
    public StaffingGapReportResponse report(StaffingGapReportRequest request) {
        LocalDate[] range = DashboardServiceImpl.range(request.from(), request.to(), clock);
        List<StaffingGap> found = gaps.findInRange(range[0], range[1], request.wardCode(), request.careServiceId());

        Map<List<Object>, long[]> rows = new LinkedHashMap<>();
        Map<String, long[]> wards = new TreeMap<>();
        for (StaffingGap g : found) {
            long[] r = rows.computeIfAbsent(
                    java.util.Arrays.asList(
                            g.getWardCode(),
                            g.getCareServiceId(),
                            g.getTimeSlot().name()),
                    k -> new long[3]);
            r[0] += g.getRequestedShifts();
            r[1] += g.getUnfilledShifts();
            r[2] += g.getWaitingCount();
            long[] w = wards.computeIfAbsent(g.getWardCode(), k -> new long[3]);
            w[0] += g.getRequestedShifts();
            w[1] += g.getUnfilledShifts();
        }
        for (Object[] active : performances.countActiveByWard()) {
            String ward = (String) active[0];
            if (request.wardCode() == null || request.wardCode().equals(ward)) {
                wards.computeIfAbsent(ward, k -> new long[3])[2] = (Long) active[1];
            }
        }

        List<GapRow> table = rows.entrySet().stream()
                .map(e -> new GapRow(
                        (String) e.getKey().get(0),
                        (UUID) e.getKey().get(1),
                        (String) e.getKey().get(2),
                        e.getValue()[0],
                        e.getValue()[1],
                        e.getValue()[2],
                        rate(e.getValue()[1], e.getValue()[0])))
                .sorted(Comparator.comparingDouble(GapRow::gapRate)
                        .reversed()
                        .thenComparing(GapRow::unfilledShifts, Comparator.reverseOrder()))
                .toList();
        List<GapHeatCell> heatmap = wards.entrySet().stream()
                .map(e -> new GapHeatCell(
                        e.getKey(),
                        e.getValue()[0],
                        e.getValue()[1],
                        e.getValue()[2],
                        rate(e.getValue()[1], e.getValue()[0])))
                .toList();

        List<GapSuggestion> suggestions = new ArrayList<>();
        for (GapRow row : table) {
            if (row.unfilledShifts() > 0 && row.gapRate() >= alertRate) {
                suggestions.add(new GapSuggestion(RAISE_HARD_SHIFT_BONUS, row.wardCode(), row.timeSlot()));
            }
        }
        for (GapHeatCell cell : heatmap) {
            if (cell.unfilledShifts() > 0 && cell.gapRate() >= alertRate) {
                suggestions.add(new GapSuggestion(BROADCAST_RECRUITMENT, cell.wardCode(), null));
            }
        }
        return new StaffingGapReportResponse(
                range[0],
                range[1],
                heatmap,
                table,
                suggestions.stream().filter(Objects::nonNull).distinct().toList());
    }

    static double rate(long unfilled, long requested) {
        if (requested == 0) {
            return unfilled > 0 ? 1 : 0;
        }
        return Math.min(1, Math.round((double) unfilled / requested * 1000) / 1000.0);
    }
}
