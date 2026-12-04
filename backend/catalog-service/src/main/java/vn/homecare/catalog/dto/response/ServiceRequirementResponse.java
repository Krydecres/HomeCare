package vn.homecare.catalog.dto.response;

import java.util.List;
import java.util.UUID;

/** Mandatory competency requirements of a service for dispatch-service & caregiver-service (API-SV07-019). */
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
