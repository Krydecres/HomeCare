package vn.homecare.customer.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Recipient or legal guardian consent record response (API-SV05-013, US-02-007). */
public record RecipientConsentResponse(
        UUID id,
        UUID careRecipientId,
        String consentType,
        boolean granted,
        String method,
        boolean guardianAttestation,
        String guardianRelationship,
        String policyVersion,
        UUID givenBy,
        Instant givenAt) {}
