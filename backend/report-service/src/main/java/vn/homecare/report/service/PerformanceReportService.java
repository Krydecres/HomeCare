package vn.homecare.report.service;

import org.springframework.data.domain.Page;
import vn.homecare.report.dto.request.PerformanceReportRequest;
import vn.homecare.report.dto.response.CaregiverPerformanceResponse;

/** Caregiver performance ranking (US-13-005). */
public interface PerformanceReportService {

    Page<CaregiverPerformanceResponse> ranking(PerformanceReportRequest request);

    /** Whole ranking (filters applied, page ignored) as CSV; the export is audited. */
    String exportCsv(PerformanceReportRequest request);
}
