package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Reconciliation discrepancy or partner dispute exception item (API-SV11-019, API-SV11-020, API-SV11-026). */
public record ReconciliationExceptionResponse(
        UUID id,
        LocalDate runDate,
        String source,
        String exceptionType,
        String externalRef,
        long diffVnd,
        String status,
        UUID assigneeId,
        String resolutionNote,
        Instant resolvedAt,
        Instant createdAt) {}
