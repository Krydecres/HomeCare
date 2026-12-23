package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record CreateRoleChangeRequest(
        @NotBlank String changeType,
        String targetCaregiverType,
        String targetTitle,
        UUID targetPartnerOrgId,
        String reason) {}
