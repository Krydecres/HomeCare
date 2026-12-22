package vn.homecare.incident.dto.request;

import jakarta.validation.constraints.NotNull;

/** API-SV14-001: SOS. */
public record RaiseSosRequest(
        @NotNull String incidentType,
        @NotNull String priority,
        Double lat,
        Double lng,
        boolean silent,
        boolean atHospital,
        String departmentName) {}
