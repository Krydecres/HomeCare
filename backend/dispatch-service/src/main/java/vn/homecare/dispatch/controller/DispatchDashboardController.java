package vn.homecare.dispatch.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.dispatch.dto.request.DispatchDashboardRequest;
import vn.homecare.dispatch.dto.response.DispatchDashboardResponse;
import vn.homecare.dispatch.service.DispatchDashboardService;

@RestController
@RequestMapping("/api/v1/dispatch/dashboard")
@PreAuthorize("hasAnyRole('DISPATCHER','ADMIN')")
public class DispatchDashboardController {
    private final DispatchDashboardService dispatchDashboardService;

    public DispatchDashboardController(DispatchDashboardService dispatchDashboardService) {
        this.dispatchDashboardService = dispatchDashboardService;
    }

    @GetMapping
    public DispatchDashboardResponse dashboard(@ModelAttribute DispatchDashboardRequest request) {
        return dispatchDashboardService.dashboard(request);
    }
}
