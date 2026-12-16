package vn.homecare.incident.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV14-005: Hành động xử lý. */
public record IncidentActionResponse(
        UUID id, UUID incidentId, UUID actorAccountId, String actionType, String note, Instant createdAt) {}
