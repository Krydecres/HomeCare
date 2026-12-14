package vn.homecare.incident.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.homecare.incident.entity.IncidentPriority;
import vn.homecare.incident.entity.IncidentStatus;
import vn.homecare.incident.entity.IncidentType;

/** API-SV14-004: Chi tiết sự cố + playbook + dòng thời gian. */
public record IncidentDetailResponse(
        UUID id,
        String incidentCode,
        IncidentType incidentType,
        IncidentPriority priority,
        IncidentStatus status,
        UUID shiftId,
        UUID careRecipientId,
        UUID reporterAccountId,
        Double lat,
        Double lng,
        boolean silent,
        boolean atHospital,
        Instant closedAt,
        Instant createdAt,
        List<IncidentActionResponse> actions) {}
