package vn.homecare.dispatch.dto.response;

import java.util.List;
import java.util.UUID;

public record ServiceRequirementResponse(
        UUID serviceId,
        String serviceCode,
        boolean medicalLicenseRequired,
        String minimumLevel,
        List<String> requiredSkills,
        int maxShiftHours,
        boolean probationAllowed) {}
