package vn.homecare.report.controller;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.report.dto.request.DashboardRequest;
import vn.homecare.report.dto.response.AdminDashboardResponse;
import vn.homecare.report.service.DashboardService;

/** API-SV15-001 (US-13-001). ADMIN only (13_RBAC). */
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final DashboardService dashboardService;

    public AdminDashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public AdminDashboardResponse getDashboard(@ParameterObject @Valid DashboardRequest request) {
        return dashboardService.dashboard(request);
    }
}
