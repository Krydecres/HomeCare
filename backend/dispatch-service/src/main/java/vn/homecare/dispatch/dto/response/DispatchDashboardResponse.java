package vn.homecare.dispatch.dto.response;

import java.time.Instant;

public record DispatchDashboardResponse(
        long searching, long offered, long assigned, long noMatch, long urgent, Instant generatedAt) {}
