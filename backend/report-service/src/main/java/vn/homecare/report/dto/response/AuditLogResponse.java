package vn.homecare.report.dto.response;

import java.time.Instant;
import java.util.UUID;

/** One audit entry (API-SV15-004, US-13-004). The IP is never returned, only whether one was recorded. */
public record AuditLogResponse(
        UUID id,
        Instant occurredAt,
        String actorRef,
        UUID actorAccountId,
        String actorRole,
        String action,
        String resourceType,
        UUID resourceId,
        String reason,
        String producer,
        String correlationId,
        boolean ipRecorded) {}
