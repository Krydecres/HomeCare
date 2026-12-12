package vn.homecare.report.service;

import org.springframework.data.domain.Page;
import tools.jackson.databind.JsonNode;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.report.dto.request.AuditLogSearchRequest;
import vn.homecare.report.dto.response.AuditLogResponse;

/** Central audit log (US-13-004, US-14-007). */
public interface AuditLogService {

    /** Stores one {@code audit.recorded} event; a duplicate delivery of the same eventId is ignored. */
    void record(EventEnvelope<JsonNode> event);

    Page<AuditLogResponse> search(AuditLogSearchRequest request);

    /** CSV (UTF-8 with BOM for Excel) of at most {@code homecare.report.export-max-rows} rows; the export is audited. */
    String exportCsv(AuditLogSearchRequest request);
}
