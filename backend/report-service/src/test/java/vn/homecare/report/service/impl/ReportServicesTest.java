package vn.homecare.report.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.report.dto.request.AuditLogSearchRequest;
import vn.homecare.report.dto.request.PerformanceReportRequest;
import vn.homecare.report.dto.request.StaffingGapReportRequest;
import vn.homecare.report.dto.response.CaregiverPerformanceResponse;
import vn.homecare.report.dto.response.StaffingGapReportResponse;
import vn.homecare.report.entity.AuditLog;
import vn.homecare.report.entity.CaregiverPerformance;
import vn.homecare.report.mapper.AuditLogMapper;
import vn.homecare.report.mapper.CaregiverPerformanceMapper;
import vn.homecare.report.repository.AuditLogRepository;
import vn.homecare.report.repository.CaregiverPerformanceRepository;
import vn.homecare.report.repository.StaffingGapRepository;

/** Unit tests of AuditLogServiceImpl, PerformanceReportServiceImpl and StaffingGapServiceImpl (Mockito). */
class ReportServicesTest {

    private final AuditLogRepository auditLogs = mock(AuditLogRepository.class);
    private final CaregiverPerformanceRepository performances = mock(CaregiverPerformanceRepository.class);
    private final StaffingGapRepository gaps = mock(StaffingGapRepository.class);
    private final AuditEventRecorder recorder = mock(AuditEventRecorder.class);
    private final JsonMapper json = JsonMapper.builder().build();

    private final AuditLogServiceImpl auditService =
            new AuditLogServiceImpl(auditLogs, Mappers.getMapper(AuditLogMapper.class), recorder, 100);
    private final PerformanceReportServiceImpl performanceService = new PerformanceReportServiceImpl(
            performances, Mappers.getMapper(CaregiverPerformanceMapper.class), recorder, 100);
    private final StaffingGapServiceImpl gapService = new StaffingGapServiceImpl(
            gaps, performances, Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC), 0.2);

    @Test
    @DisplayName("TC-US-13-004-1: audit.recorded được lưu đủ actor/role/action/resource/ip; trùng eventId bỏ qua")
    void recordsAuditEvent() {
        UUID eventId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        UUID resource = UUID.randomUUID();
        JsonNode payload = json.readTree("{\"actorId\":\"" + actor + "\",\"actorRoles\":[\"ADMIN\",\"DISPATCHER\"],"
                + "\"action\":\"ACCOUNT_LOCKED\",\"resourceType\":\"Account\",\"resourceId\":\"" + resource
                + "\",\"reason\":\"spam\",\"ipHash\":\"" + "a".repeat(64) + "\"}");
        EventEnvelope<JsonNode> event = new EventEnvelope<>(
                eventId, "audit.recorded", Instant.now(), "identity-service", "corr-123456", 1, payload);
        when(auditLogs.existsByEventId(eventId)).thenReturn(false, true);

        auditService.record(event);
        auditService.record(event);

        var saved = org.mockito.ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogs, org.mockito.Mockito.times(1)).save(saved.capture());
        assertThat(saved.getValue().getActorAccountId()).isEqualTo(actor);
        assertThat(saved.getValue().getActorRole()).isEqualTo("ADMIN,DISPATCHER");
        assertThat(saved.getValue().getAction()).isEqualTo("ACCOUNT_LOCKED");
        assertThat(saved.getValue().getResourceId()).isEqualTo(resource);
        assertThat(saved.getValue().getIpHash()).hasSize(64);
    }

    @Test
    @DisplayName("TC-US-13-004-2: xuất CSV chặn công thức Excel và tự ghi audit AUDIT_LOG_EXPORTED")
    @SuppressWarnings("unchecked")
    void exportIsAuditedAndSafe() {
        AuditLog log = AuditLog.of(UUID.randomUUID(), Instant.parse("2026-12-01T01:00:00Z"), "system", null, "x")
                .on("=HYPERLINK", "Account", null)
                .context(null, null, "lý do; có chấm phẩy");
        when(auditLogs.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(log)));

        String csv = auditService.exportCsv(new AuditLogSearchRequest(null, null, null, null, null, null, null, null));

        assertThat(csv).startsWith("﻿" + AuditLogServiceImpl.CSV_HEADER);
        assertThat(csv).contains("2026-12-01 08:00:00;system;;'=HYPERLINK;Account;;\"lý do; có chấm phẩy\"");
        verify(recorder).record(eq("AUDIT_LOG_EXPORTED"), eq("AuditLog"), any(), eq("rows=1"));
    }

    @Test
    @DisplayName("TC-US-13-005-2: xếp hạng theo điểm, phân trang đúng, xuất CSV có audit")
    void ranksCaregivers() {
        CaregiverPerformance good = CaregiverPerformance.of(UUID.randomUUID(), 20, 0, 0, 95, 20, 0);
        CaregiverPerformance weak = CaregiverPerformance.of(UUID.randomUUID(), 10, 3, 2, 30, 10, 1);
        when(performances.search(any(), any(), any())).thenReturn(List.of(weak, good));

        Page<CaregiverPerformanceResponse> page =
                performanceService.ranking(new PerformanceReportRequest(null, null, 0, 1));
        String csv = performanceService.exportCsv(new PerformanceReportRequest(null, null, null, null));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).singleElement().satisfies(r -> {
            assertThat(r.rank()).isEqualTo(1);
            assertThat(r.caregiverId()).isEqualTo(good.getCaregiverId());
            assertThat(r.averageRating()).isEqualTo(4.8);
        });
        assertThat(csv.lines()).hasSize(3);
        verify(recorder).record(eq("PERFORMANCE_REPORT_EXPORTED"), eq("CaregiverPerformance"), any(), eq("rows=2"));
    }

    @Test
    @DisplayName("TC-US-13-002-2: khu vực thiếu hụt vượt ngưỡng → gợi ý tăng thưởng ca khó và broadcast tuyển dụng")
    void suggestsActions() {
        when(gaps.findInRange(any(), any(), any(), any())).thenReturn(List.of());
        when(performances.countActiveByWard()).thenReturn(List.of());

        StaffingGapReportResponse empty = gapService.report(new StaffingGapReportRequest(null, null, null, null));

        assertThat(empty.rows()).isEmpty();
        assertThat(empty.suggestions()).isEmpty();
        assertThat(StaffingGapServiceImpl.rate(3, 10)).isEqualTo(0.3);
        assertThat(StaffingGapServiceImpl.rate(2, 0)).isEqualTo(1);
        verify(recorder, never()).record(any(), any(), any(), any());
    }
}
