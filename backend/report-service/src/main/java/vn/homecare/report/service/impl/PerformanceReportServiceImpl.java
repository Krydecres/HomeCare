package vn.homecare.report.service.impl;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.report.dto.request.PerformanceReportRequest;
import vn.homecare.report.dto.response.CaregiverPerformanceResponse;
import vn.homecare.report.entity.CaregiverPerformance;
import vn.homecare.report.mapper.CaregiverPerformanceMapper;
import vn.homecare.report.repository.CaregiverPerformanceRepository;
import vn.homecare.report.service.PerformanceReportService;

@Service
public class PerformanceReportServiceImpl implements PerformanceReportService {

    static final String CSV_HEADER =
            "rank;caregiver_id;ward_code;level;completed_shifts;cancelled_shifts;no_show;average_rating;rating_count;"
                    + "incidents;score";

    private final CaregiverPerformanceRepository repository;
    private final CaregiverPerformanceMapper mapper;
    private final AuditEventRecorder auditEventRecorder;
    private final int maxRows;

    public PerformanceReportServiceImpl(
            CaregiverPerformanceRepository repository,
            CaregiverPerformanceMapper mapper,
            AuditEventRecorder auditEventRecorder,
            @Value("${homecare.report.export-max-rows:10000}") int maxRows) {
        this.repository = repository;
        this.mapper = mapper;
        this.auditEventRecorder = auditEventRecorder;
        this.maxRows = maxRows;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CaregiverPerformanceResponse> ranking(PerformanceReportRequest request) {
        List<CaregiverPerformanceResponse> ranked = ranked(request);
        int size = request.sizeOrDefault();
        int fromIndex = Math.min(ranked.size(), request.pageOrDefault() * size);
        int toIndex = Math.min(ranked.size(), fromIndex + size);
        return new PageImpl<>(
                ranked.subList(fromIndex, toIndex), PageRequest.of(request.pageOrDefault(), size), ranked.size());
    }

    @Override
    @Transactional
    public String exportCsv(PerformanceReportRequest request) {
        StringBuilder csv = new StringBuilder("﻿").append(CSV_HEADER).append('\n');
        List<CaregiverPerformanceResponse> ranked = ranked(request);
        for (CaregiverPerformanceResponse r : ranked) {
            csv.append(r.rank())
                    .append(';')
                    .append(r.caregiverId())
                    .append(';')
                    .append(AuditLogServiceImpl.csvCell(r.wardCode()))
                    .append(';')
                    .append(AuditLogServiceImpl.csvCell(r.level()))
                    .append(';')
                    .append(r.completedShifts())
                    .append(';')
                    .append(r.cancelledShifts())
                    .append(';')
                    .append(r.noShowCount())
                    .append(';')
                    .append(String.valueOf(r.averageRating()).replace('.', ','))
                    .append(';')
                    .append(r.ratingCount())
                    .append(';')
                    .append(r.incidentCount())
                    .append(';')
                    .append(String.valueOf(r.score()).replace('.', ','))
                    .append('\n');
        }
        auditEventRecorder.record(
                "PERFORMANCE_REPORT_EXPORTED", "CaregiverPerformance", UUID.randomUUID(), "rows=" + ranked.size());
        return csv.toString();
    }

    /** Highest score first; ties broken by more completed shifts. */
    private List<CaregiverPerformanceResponse> ranked(PerformanceReportRequest request) {
        List<CaregiverPerformance> rows =
                repository.search(request.wardCode(), request.level(), Limit.of(maxRows)).stream()
                        .sorted(Comparator.comparingDouble(CaregiverPerformance::score)
                                .reversed()
                                .thenComparing(CaregiverPerformance::getCompletedShifts, Comparator.reverseOrder()))
                        .toList();
        return IntStream.range(0, rows.size())
                .mapToObj(i -> mapper.toResponse(rows.get(i), i + 1))
                .toList();
    }
}
