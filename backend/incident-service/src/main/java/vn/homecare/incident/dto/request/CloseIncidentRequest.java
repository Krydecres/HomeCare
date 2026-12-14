package vn.homecare.incident.dto.request;

import jakarta.validation.constraints.NotNull;

/** API-SV14-006: Đóng sự cố. */
public record CloseIncidentRequest(@NotNull String resolutionNote) {}
