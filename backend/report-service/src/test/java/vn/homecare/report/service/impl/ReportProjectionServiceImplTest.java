package vn.homecare.report.service.impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.report.repository.CaregiverPerformanceRepository;
import vn.homecare.report.repository.DailyMetricRepository;
import vn.homecare.report.repository.StaffingGapRepository;

class ReportProjectionServiceImplTest {

    private final DailyMetricRepository metrics = mock(DailyMetricRepository.class);
    private final StaffingGapRepository gaps = mock(StaffingGapRepository.class);
    private final CaregiverPerformanceRepository performances = mock(CaregiverPerformanceRepository.class);
    private final ReportProjectionServiceImpl service = new ReportProjectionServiceImpl(metrics, gaps, performances);
    private final JsonMapper json = JsonMapper.builder().build();

    /** 2026-12-01 02:00 UTC = 09:00 in Viet Nam. */
    private static final Instant AT = Instant.parse("2026-12-01T02:00:00Z");

    private EventEnvelope<JsonNode> event(String type, String payload) {
        return new EventEnvelope<>(UUID.randomUUID(), type, AT, "test", null, 1, json.readTree(payload));
    }

    @Test
    @DisplayName("TC-US-13-001-1: booking.created tăng số đơn theo phường và ghi nhu cầu ca theo khung giờ")
    void bookingCreatedCountsDemand() {
        UUID service1 = UUID.randomUUID();
        service.apply(event(
                "booking.created",
                "{\"wardCode\":\"QNN\",\"careServiceId\":\"" + service1
                        + "\",\"startTime\":\"2026-12-02T12:30:00Z\",\"shiftCount\":3}"));

        verify(metrics)
                .increment(
                        any(),
                        eq(LocalDate.of(2026, 12, 1)),
                        eq("QNN"),
                        eq(service1),
                        eq("BOOKINGS_CREATED"),
                        eq(BigDecimal.ONE));
        // 12:30 UTC = 19:30 Viet Nam → EVENING
        verify(gaps)
                .increment(
                        any(),
                        eq(LocalDate.of(2026, 12, 2)),
                        eq("QNN"),
                        eq(service1),
                        eq("EVENING"),
                        eq(3),
                        eq(0),
                        eq(0));
    }

    @Test
    @DisplayName("TC-US-13-002-1: dispatch.no-match ghi ca không ghép được và người chờ")
    void noMatchCountsUnfilled() {
        service.apply(event(
                "dispatch.no-match",
                "{\"wardCode\":\"QNN\",\"startTime\":\"2026-12-01T16:00:00Z\",\"waitlisted\":true}"));

        verify(metrics).increment(any(), any(), eq("QNN"), isNull(), eq("SHIFTS_UNFILLED"), eq(BigDecimal.ONE));
        // 16:00 UTC = 23:00 Viet Nam → NIGHT
        verify(gaps).increment(any(), any(), eq("QNN"), isNull(), eq("NIGHT"), eq(0), eq(1), eq(1));
    }

    @Test
    @DisplayName("TC-US-13-005-1: shift.completed và review.submitted cộng dồn hiệu suất nhân viên")
    void performanceCounters() {
        UUID caregiver = UUID.randomUUID();
        service.apply(event("shift.completed", "{\"caregiverId\":\"" + caregiver + "\"}"));
        service.apply(event(
                "review.submitted", "{\"targetType\":\"CAREGIVER\",\"targetId\":\"" + caregiver + "\",\"rating\":4}"));

        verify(performances).increment(eq(caregiver), eq(1), eq(0), eq(0), eq(0), eq(0), eq(0), eq(AT));
        verify(performances).increment(eq(caregiver), eq(0), eq(0), eq(0), eq(4), eq(1), eq(0), isNull());
    }

    @Test
    void invalidRatingIsIgnored() {
        service.apply(event(
                "review.submitted",
                "{\"targetType\":\"CAREGIVER\",\"targetId\":\"" + UUID.randomUUID() + "\",\"rating\":9}"));

        verify(performances, never())
                .increment(any(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt(), any());
    }

    @Test
    void missingWardFallsBackToUnknownAndRevenueUsesAmount() {
        service.apply(event("payment.succeeded", "{\"amount\":350000}"));

        verify(metrics)
                .increment(any(), any(), eq("UNKNOWN"), isNull(), eq("REVENUE_VND"), eq(BigDecimal.valueOf(350000)));
    }

    @Test
    void unknownEventIsIgnored() {
        service.apply(event("catalog.price-changed", "{}"));

        verifyNoInteractions(metrics, gaps, performances);
    }
}
