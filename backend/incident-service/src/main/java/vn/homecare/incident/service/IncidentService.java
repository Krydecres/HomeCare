package vn.homecare.incident.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.incident.dto.request.*;
import vn.homecare.incident.dto.response.*;

/** SOS + sự cố (API-SV14-001→007). */
public interface IncidentService {

    IncidentResponse raiseSos(Jwt jwt, RaiseSosRequest request);

    IncidentResponse reportIncident(Jwt jwt, ReportIncidentRequest request);

    List<IncidentSummaryResponse> searchIncidents(Jwt jwt, IncidentSearchRequest request);

    IncidentDetailResponse getIncident(Jwt jwt, UUID incidentId);

    IncidentActionResponse addAction(Jwt jwt, UUID incidentId, AddIncidentActionRequest request);

    IncidentResponse closeIncident(Jwt jwt, UUID incidentId, CloseIncidentRequest request);

    IncidentReportResponse getIncidentReport(Jwt jwt, UUID incidentId);
}
