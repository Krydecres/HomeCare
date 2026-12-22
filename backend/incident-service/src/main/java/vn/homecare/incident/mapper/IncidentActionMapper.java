package vn.homecare.incident.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.incident.dto.request.AddIncidentActionRequest;
import vn.homecare.incident.dto.response.IncidentActionResponse;
import vn.homecare.incident.entity.IncidentAction;

@Mapper(componentModel = "spring")
public interface IncidentActionMapper {

    @Mapping(target = "incidentId", source = "incident.id")
    IncidentActionResponse toResponse(IncidentAction entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    IncidentAction toEntity(AddIncidentActionRequest request);
}
