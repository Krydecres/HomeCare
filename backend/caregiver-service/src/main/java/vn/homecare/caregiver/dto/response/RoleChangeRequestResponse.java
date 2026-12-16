package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record RoleChangeRequestResponse(
        UUID id,
        String changeType,
        String targetCaregiverType,
        String targetTitle,
        UUID targetPartnerOrgId,
        String status,
        Instant createdAt,
        UUID decidedBy,
        Instant decidedAt,
        String rejectReason) {}
