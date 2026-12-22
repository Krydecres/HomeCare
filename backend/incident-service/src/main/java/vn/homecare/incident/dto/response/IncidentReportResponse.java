package vn.homecare.incident.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV14-007: Báo cáo sự cố. */
public record IncidentReportResponse(UUID id, UUID incidentId, String content, Instant lockedAt, Instant createdAt) {}
