package vn.homecare.report.controller;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.report.dto.request.StaffingGapReportRequest;
import vn.homecare.report.dto.response.StaffingGapReportResponse;
import vn.homecare.report.service.StaffingGapService;

/** API-SV15-002 (US-13-002). ADMIN only (13_RBAC). */
@RestController
@RequestMapping("/api/v1/admin/reports/staffing-gaps")
@PreAuthorize("hasRole('ADMIN')")
public class StaffingReportController {

    private final StaffingGapService staffingGapService;

    public StaffingReportController(StaffingGapService staffingGapService) {
        this.staffingGapService = staffingGapService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public StaffingGapReportResponse getStaffingGaps(@ParameterObject @Valid StaffingGapReportRequest request) {
        return staffingGapService.report(request);
    }
}
