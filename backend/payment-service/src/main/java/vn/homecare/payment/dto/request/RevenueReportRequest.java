package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;

/** Query revenue & tax report from double-entry ledger (API-SV11-021, API-SV11-022, US-10-013, US-10-014). */
public record RevenueReportRequest(
        LocalDate fromDate,
        LocalDate toDate,
        @Pattern(regexp = "\\d{4}-\\d{2}") String period) {}
