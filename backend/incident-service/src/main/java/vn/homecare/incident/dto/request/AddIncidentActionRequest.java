package vn.homecare.incident.dto.request;

import jakarta.validation.constraints.NotNull;

/** API-SV14-005: Ghi hành động xử lý. */
public record AddIncidentActionRequest(@NotNull String actionType, String note) {}
