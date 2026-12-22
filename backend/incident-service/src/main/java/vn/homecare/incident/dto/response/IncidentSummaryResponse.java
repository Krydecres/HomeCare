package vn.homecare.incident.dto.response;

import java.time.Instant;
import java.util.UUID;
import vn.homecare.incident.entity.IncidentPriority;
import vn.homecare.incident.entity.IncidentStatus;
import vn.homecare.incident.entity.IncidentType;

/** API-SV14-003: Tóm tắt sự cố cho bảng. */
public record IncidentSummaryResponse(
        UUID id,
        String incidentCode,
        IncidentType incidentType,
        IncidentPriority priority,
        IncidentStatus status,
        UUID reporterAccountId,
        Double lat,
        Double lng,
        Instant createdAt) {}
