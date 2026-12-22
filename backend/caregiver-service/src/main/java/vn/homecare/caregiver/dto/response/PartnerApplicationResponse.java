package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record PartnerApplicationResponse(
        UUID caregiverId,
        String displayName,
        String caregiverType,
        String title,
        String status,
        Instant submittedAt,
        UUID partnerOrgId) {}
