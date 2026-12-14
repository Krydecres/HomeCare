package vn.homecare.incident.mapper;

import vn.homecare.incident.dto.response.IncidentResponse;
import vn.homecare.incident.dto.response.IncidentSummaryResponse;
import vn.homecare.incident.entity.Incident;

/** Manual mapper for Incident. */
public interface IncidentMapper {

    IncidentResponse toResponse(Incident entity);

    IncidentSummaryResponse toSummary(Incident entity);

    vn.homecare.incident.dto.response.IncidentDetailResponse toDetail(Incident entity);
}
