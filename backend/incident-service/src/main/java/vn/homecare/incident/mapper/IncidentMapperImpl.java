package vn.homecare.incident.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.springframework.stereotype.Component;
import vn.homecare.incident.dto.response.IncidentDetailResponse;
import vn.homecare.incident.dto.response.IncidentResponse;
import vn.homecare.incident.dto.response.IncidentSummaryResponse;
import vn.homecare.incident.entity.Incident;

/** Manual mapper for Incident. */
@Component
public class IncidentMapperImpl implements IncidentMapper {

    private final ObjectMapper objectMapper;

    public IncidentMapperImpl(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    private Double[] parseLocation(String locationJson) {
        if (locationJson == null || locationJson.isBlank()) {
            return new Double[] {null, null};
        }
        try {
            JsonNode node = objectMapper.readTree(locationJson);
            JsonNode coords = node.path("coordinates");
            if (coords.isArray() && coords.size() >= 2) {
                return new Double[] {coords.get(0).asDouble(), coords.get(1).asDouble()};
            }
        } catch (Exception e) {
            // ignore
        }
        return new Double[] {null, null};
    }

    @Override
    public IncidentResponse toResponse(Incident entity) {
        Double[] ll = parseLocation(entity.getLocation());
        return new IncidentResponse(
                entity.getId(),
                entity.getIncidentCode(),
                entity.getIncidentType(),
                entity.getPriority(),
                entity.getStatus(),
                entity.getShiftId(),
                entity.getCareRecipientId(),
                entity.getReporterAccountId(),
                ll[0],
                ll[1],
                entity.isSilent(),
                entity.isAtHospital(),
                entity.getClosedAt(),
                entity.getCreatedAt());
    }

    @Override
    public IncidentSummaryResponse toSummary(Incident entity) {
        Double[] ll = parseLocation(entity.getLocation());
        return new IncidentSummaryResponse(
                entity.getId(),
                entity.getIncidentCode(),
                entity.getIncidentType(),
                entity.getPriority(),
                entity.getStatus(),
                entity.getReporterAccountId(),
                ll[0],
                ll[1],
                entity.getCreatedAt());
    }

    @Override
    public IncidentDetailResponse toDetail(Incident entity) {
        Double[] ll = parseLocation(entity.getLocation());
        return new IncidentDetailResponse(
                entity.getId(),
                entity.getIncidentCode(),
                entity.getIncidentType(),
                entity.getPriority(),
                entity.getStatus(),
                entity.getShiftId(),
                entity.getCareRecipientId(),
                entity.getReporterAccountId(),
                ll[0],
                ll[1],
                entity.isSilent(),
                entity.isAtHospital(),
                entity.getClosedAt(),
                entity.getCreatedAt(),
                List.of());
    }
}
