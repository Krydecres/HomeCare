package vn.homecare.incident.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** API-SV14-002: Báo sự cố. */
public record ReportIncidentRequest(
        @NotNull String incidentType,
        @NotNull String priority,
        UUID shiftId,
        UUID careRecipientId,
        Double lat,
        Double lng,
        String description) {}
