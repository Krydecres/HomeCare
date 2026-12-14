package vn.homecare.payment.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.payment.dto.request.RevenueReportRequest;
import vn.homecare.payment.dto.response.RevenueReportResponse;
import vn.homecare.payment.service.RevenueReportService;

/** Ledger-based revenue & PIT tax report and Excel (.xlsx) export (API-SV11-021, API-SV11-022). */
@RestController
@RequestMapping("/api/v1/admin/reports/revenue")
public class RevenueReportController {

    private final RevenueReportService revenueReportService;

    public RevenueReportController(RevenueReportService revenueReportService) {
        this.revenueReportService = revenueReportService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ACCOUNTANT', 'ADMIN')")
    public RevenueReportResponse getRevenueReport(@Valid RevenueReportRequest request) {
        return revenueReportService.getRevenueReport(request);
    }

    @GetMapping(value = "/export", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    @PreAuthorize("hasRole('ACCOUNTANT')")
    public ResponseEntity<byte[]> exportRevenueXlsx(@Valid RevenueReportRequest request) {
        byte[] bytes = revenueReportService.exportRevenueXlsx(request);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"revenue-report.xlsx\"")
                .body(bytes);
    }
}
