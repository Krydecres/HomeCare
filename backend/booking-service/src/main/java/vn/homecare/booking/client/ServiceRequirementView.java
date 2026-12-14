package vn.homecare.booking.client;

import java.util.List;
import java.util.UUID;

/** Response payload from catalog-service API-SV07-019 ({@code GET /internal/v1/services/{id}/requirements}). */
public record ServiceRequirementView(
        UUID careServiceId,
        String code,
        String category,
        boolean requiresMedical,
        boolean requiresPrescription,
        String staffType,
        String minLevel,
        int minDurationHours,
        int requiredStaffCount,
        List<String> requiredSkills) {}
