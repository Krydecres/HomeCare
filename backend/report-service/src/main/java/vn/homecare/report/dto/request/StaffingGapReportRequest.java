package vn.homecare.report.dto.request;

import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.UUID;

/** API-SV15-002 filters (US-13-002): date range (default last 30 days), ward, service. */
public record StaffingGapReportRequest(
        LocalDate from,
        LocalDate to,
        @Pattern(regexp = "[A-Za-z0-9_-]{1,10}") String wardCode,
        UUID careServiceId) {}
