package vn.homecare.report.controller;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.report.dto.request.PerformanceReportRequest;
import vn.homecare.report.dto.response.CaregiverPerformanceResponse;
import vn.homecare.report.service.PerformanceReportService;

/** API-SV15-003, API-SV15-006 (US-13-005). ADMIN only (13_RBAC). */
@RestController
@RequestMapping("/api/v1/admin/reports/caregiver-performance")
@PreAuthorize("hasRole('ADMIN')")
public class PerformanceReportController {

    private final PerformanceReportService performanceReportService;

    public PerformanceReportController(PerformanceReportService performanceReportService) {
        this.performanceReportService = performanceReportService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<CaregiverPerformanceResponse> getCaregiverPerformance(
            @ParameterObject @Valid PerformanceReportRequest request) {
        return performanceReportService.ranking(request);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportCaregiverPerformance(@ParameterObject @Valid PerformanceReportRequest request) {
        byte[] body = performanceReportService.exportCsv(request).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("caregiver-performance.csv")
                                .build()
                                .toString())
                .body(body);
    }
}
