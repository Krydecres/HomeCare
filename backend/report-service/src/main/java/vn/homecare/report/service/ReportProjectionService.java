package vn.homecare.report.service;

import tools.jackson.databind.JsonNode;
import vn.homecare.common.event.EventEnvelope;

/**
 * Builds the report read models (daily_metrics, staffing_gaps, caregiver_performances) from business events of other
 * services (09_Service_Catalog SV15: "chỉ ĐỌC dữ liệu từ event"). Unknown event types are ignored.
 */
public interface ReportProjectionService {

    void apply(EventEnvelope<JsonNode> event);
}
