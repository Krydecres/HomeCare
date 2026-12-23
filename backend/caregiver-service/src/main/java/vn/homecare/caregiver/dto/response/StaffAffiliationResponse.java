package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record StaffAffiliationResponse(
        UUID id,
        UUID caregiverId,
        UUID partnerOrgId,
        String status,
        UUID approvedBy,
        Instant approvedAt,
        Instant endedAt,
        String assessmentNote) {}
