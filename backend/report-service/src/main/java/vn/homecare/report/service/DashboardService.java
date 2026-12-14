package vn.homecare.report.service;

import vn.homecare.report.dto.request.DashboardRequest;
import vn.homecare.report.dto.response.AdminDashboardResponse;

/** Admin dashboard (US-13-001) from the daily_metrics read model. */
public interface DashboardService {

    AdminDashboardResponse dashboard(DashboardRequest request);
}
