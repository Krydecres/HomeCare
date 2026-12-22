package vn.homecare.dispatch.service;

import vn.homecare.dispatch.dto.request.DispatchDashboardRequest;
import vn.homecare.dispatch.dto.response.DispatchDashboardResponse;

public interface DispatchDashboardService {
    DispatchDashboardResponse dashboard(DispatchDashboardRequest request);
}
