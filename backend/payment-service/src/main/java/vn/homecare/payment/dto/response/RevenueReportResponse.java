package vn.homecare.payment.dto.response;

import java.time.LocalDate;

/** Ledger-based revenue, partner share & tax withholding report (API-SV11-021, US-10-013, US-10-014). */
public record RevenueReportResponse(
        LocalDate fromDate,
        LocalDate toDate,
        String period,
        long grossCapturedVnd,
        long totalRefundedVnd,
        long caregiverEarningsVnd,
        long partnerHospitalShareVnd,
        long platformCommissionVnd,
        long taxWithheldVnd,
        long tipsVnd) {}
