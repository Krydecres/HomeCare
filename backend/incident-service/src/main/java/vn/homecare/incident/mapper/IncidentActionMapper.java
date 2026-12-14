package vn.homecare.incident.mapper;

import vn.homecare.incident.dto.request.AddIncidentActionRequest;
import vn.homecare.incident.dto.response.IncidentActionResponse;
import vn.homecare.incident.entity.IncidentAction;

/** Manual mapper for IncidentAction. */
public interface IncidentActionMapper {

    IncidentActionResponse toResponse(IncidentAction entity);

    IncidentAction toEntity(AddIncidentActionRequest request);
}
