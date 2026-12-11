package vn.homecare.payment.service;

import vn.homecare.payment.dto.request.RevenueReportRequest;
import vn.homecare.payment.dto.response.RevenueReportResponse;

/** Double-entry ledger revenue report & XLSX workbook generator (US-10-013, US-10-014, API-SV11-021, 022). */
public interface RevenueReportService {

    RevenueReportResponse getRevenueReport(RevenueReportRequest request);

    byte[] exportRevenueXlsx(RevenueReportRequest request);
}
