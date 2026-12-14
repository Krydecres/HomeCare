package vn.homecare.report.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** API-SV15-003 / 006 filters (US-13-005): ward, caregiver level C1..C5, ranking page. */
public record PerformanceReportRequest(
        @Pattern(regexp = "[A-Za-z0-9_-]{1,10}") String wardCode,
        @Pattern(regexp = "C[1-5]") String level,
        @Min(0) Integer page,
        @Min(1) @Max(100) Integer size) {

    public int pageOrDefault() {
        return page == null ? 0 : page;
    }

    public int sizeOrDefault() {
        return size == null ? 20 : size;
    }
}
