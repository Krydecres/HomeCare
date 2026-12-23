package vn.homecare.caregiver.dto.response;

import java.util.List;
import java.util.UUID;

/** Local view of catalog-service API-SV07-019. */
public record ServiceRequirementResponse(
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
