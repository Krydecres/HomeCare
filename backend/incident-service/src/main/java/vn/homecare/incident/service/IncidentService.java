package vn.homecare.incident.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.incident.dto.request.*;
import vn.homecare.incident.dto.response.*;

/** SOS + sự cố (API-SV14-001→007). */
public interface IncidentService {

    IncidentResponse raiseSos(RaiseSosRequest request);

    IncidentResponse reportIncident(ReportIncidentRequest request);

    List<IncidentSummaryResponse> searchIncidents(IncidentSearchRequest request);

    IncidentDetailResponse getIncident(UUID incidentId);

    IncidentActionResponse addAction(UUID incidentId, AddIncidentActionRequest request);

    IncidentResponse closeIncident(UUID incidentId, CloseIncidentRequest request);

    IncidentReportResponse getIncidentReport(UUID incidentId);
}
