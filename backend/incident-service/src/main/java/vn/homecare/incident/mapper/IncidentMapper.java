package vn.homecare.incident.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import vn.homecare.incident.dto.response.IncidentDetailResponse;
import vn.homecare.incident.dto.response.IncidentResponse;
import vn.homecare.incident.dto.response.IncidentSummaryResponse;
import vn.homecare.incident.entity.Incident;

@Mapper(componentModel = "spring")
public interface IncidentMapper {

    @Mapping(target = "lat", source = "location", qualifiedByName = "parseLatitude")
    @Mapping(target = "lng", source = "location", qualifiedByName = "parseLongitude")
    IncidentResponse toResponse(Incident entity);

    @Mapping(target = "lat", source = "location", qualifiedByName = "parseLatitude")
    @Mapping(target = "lng", source = "location", qualifiedByName = "parseLongitude")
    IncidentSummaryResponse toSummary(Incident entity);

    @Mapping(target = "lat", source = "location", qualifiedByName = "parseLatitude")
    @Mapping(target = "lng", source = "location", qualifiedByName = "parseLongitude")
    @Mapping(target = "actions", ignore = true)
    IncidentDetailResponse toDetail(Incident entity);

    @Named("parseLatitude")
    static Double parseLatitude(String locationJson) {
        if (locationJson == null || locationJson.isBlank()) {
            return null;
        }
        try {
            var node = com.fasterxml.jackson.databind.ObjectMapper.class
                    .getDeclaredConstructor()
                    .newInstance()
                    .readTree(locationJson);
            var coords = node.path("coordinates");
            if (coords.isArray() && coords.size() >= 2) {
                return coords.get(1).asDouble();
            }
        } catch (Exception e) {
            // ignore
        }
        return null;
    }

    @Named("parseLongitude")
    static Double parseLongitude(String locationJson) {
        if (locationJson == null || locationJson.isBlank()) {
            return null;
        }
        try {
            var node = com.fasterxml.jackson.databind.ObjectMapper.class
                    .getDeclaredConstructor()
                    .newInstance()
                    .readTree(locationJson);
            var coords = node.path("coordinates");
            if (coords.isArray() && coords.size() >= 2) {
                return coords.get(0).asDouble();
            }
        } catch (Exception e) {
            // ignore
        }
        return null;
    }
}
