package vn.homecare.report.service;

import vn.homecare.report.dto.request.StaffingGapReportRequest;
import vn.homecare.report.dto.response.StaffingGapReportResponse;

/** Staffing gaps by ward × service × time slot (US-13-002). */
public interface StaffingGapService {

    StaffingGapReportResponse report(StaffingGapReportRequest request);
}
