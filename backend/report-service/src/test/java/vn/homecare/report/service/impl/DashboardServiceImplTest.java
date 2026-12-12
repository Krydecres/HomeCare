package vn.homecare.report.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.report.dto.request.DashboardRequest;
import vn.homecare.report.dto.response.AdminDashboardResponse;
import vn.homecare.report.entity.MetricCode;
import vn.homecare.report.repository.CaregiverPerformanceRepository;
import vn.homecare.report.repository.DailyMetricRepository;

class DashboardServiceImplTest {

    private final DailyMetricRepository metrics = mock(DailyMetricRepository.class);
    private final CaregiverPerformanceRepository performances = mock(CaregiverPerformanceRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T03:00:00Z"), ZoneOffset.UTC);
    private final DashboardServiceImpl service = new DashboardServiceImpl(metrics, performances, clock);

    @Test
    @DisplayName("TC-US-13-001-2: KPI tính tỷ lệ hủy, tỷ lệ ghép, doanh thu trừ hoàn tiền; mặc định 30 ngày")
    void computesKpis() {
        LocalDate to = LocalDate.of(2026, 12, 1);
        LocalDate from = to.minusDays(29);
        when(metrics.totals(eq(from), eq(to), isNull(), isNull()))
                .thenReturn(List.of(
                        new Object[] {MetricCode.BOOKINGS_CREATED, BigDecimal.valueOf(40)},
                        new Object[] {MetricCode.BOOKINGS_CANCELLED, BigDecimal.valueOf(4)},
                        new Object[] {MetricCode.SHIFTS_UNFILLED, BigDecimal.valueOf(10)},
                        new Object[] {MetricCode.REVENUE_VND, BigDecimal.valueOf(5_000_000)},
                        new Object[] {MetricCode.REFUNDS_VND, BigDecimal.valueOf(200_000)}));
        when(metrics.dailySeries(any(), any(), any(), any(), any()))
                .thenReturn(List.<Object[]>of(new Object[] {to, MetricCode.BOOKINGS_CREATED, BigDecimal.valueOf(3)}));
        when(metrics.byWard(any(), any(), any(), any()))
                .thenReturn(
                        List.<Object[]>of(new Object[] {"QNN", MetricCode.SHIFTS_UNFILLED, BigDecimal.valueOf(10)}));
        when(performances.countActiveByWard()).thenReturn(List.<Object[]>of(new Object[] {"QNN", 7L}));
        when(performances.countActive(null)).thenReturn(7L);

        AdminDashboardResponse r = service.dashboard(new DashboardRequest(null, null, null, null));

        assertThat(r.from()).isEqualTo(from);
        assertThat(r.cancellationRate()).isEqualTo(0.1);
        assertThat(r.fillRate()).isEqualTo(0.75);
        assertThat(r.revenueVnd()).isEqualTo(4_800_000);
        assertThat(r.activeCaregivers()).isEqualTo(7);
        assertThat(r.series()).hasSize(30);
        assertThat(r.series().getLast().bookingsCreated()).isEqualTo(3);
        assertThat(r.byWard()).singleElement().satisfies(w -> {
            assertThat(w.shiftsUnfilled()).isEqualTo(10);
            assertThat(w.activeCaregivers()).isEqualTo(7);
        });
    }

    @Test
    @DisplayName("TC-US-13-001-3: khoảng thời gian ngược hoặc quá 366 ngày → 400 REPORT_RANGE_INVALID")
    void rejectsBadRange() {
        DashboardRequest reversed =
                new DashboardRequest(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1), null, null);
        DashboardRequest tooLong =
                new DashboardRequest(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 1), null, null);

        assertThatThrownBy(() -> service.dashboard(reversed))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("REPORT_RANGE_INVALID");
        assertThatThrownBy(() -> service.dashboard(tooLong)).isInstanceOf(BusinessException.class);
    }
}
