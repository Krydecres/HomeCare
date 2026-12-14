package vn.homecare.incident.mapper;

import org.springframework.stereotype.Component;
import vn.homecare.incident.dto.request.AddIncidentActionRequest;
import vn.homecare.incident.dto.response.IncidentActionResponse;
import vn.homecare.incident.entity.IncidentAction;

/** Manual mapper for IncidentAction. */
@Component
public class IncidentActionMapperImpl implements IncidentActionMapper {

    @Override
    public IncidentActionResponse toResponse(IncidentAction entity) {
        return new IncidentActionResponse(
                entity.getId(),
                entity.getIncident().getId(),
                entity.getActorAccountId(),
                entity.getActionType(),
                entity.getNoteEnc(),
                entity.getCreatedAt());
    }

    @Override
    public IncidentAction toEntity(AddIncidentActionRequest request) {
        throw new UnsupportedOperationException("Use constructor directly");
    }
}
