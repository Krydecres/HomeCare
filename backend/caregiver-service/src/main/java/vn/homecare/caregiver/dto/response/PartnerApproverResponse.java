package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record PartnerApproverResponse(
        UUID id, UUID partnerOrgId, UUID accountId, boolean active, Instant invitedAt, Instant revokedAt) {}
