package vn.homecare.dispatch.dto.request;

import java.time.Instant;

public record DispatchDashboardRequest(Instant from, Instant to) {}
