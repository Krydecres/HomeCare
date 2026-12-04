package vn.homecare.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Record recipient or legal guardian consent (API-SV05-013, US-02-007). */
public record RecordRecipientConsentRequest(
        @NotBlank @Pattern(regexp = "CARE|PHOTO|DATA_SHARING")
        String consentType,

        Boolean granted,

        @NotBlank @Pattern(regexp = "OTP|GUARDIAN_ATTESTATION|FIRST_SHIFT_SIGNATURE")
        String method,

        Boolean guardianAttestation,
        @Size(max = 30) String guardianRelationship,
        @Size(max = 20) String policyVersion,
        @Size(max = 255) String documentKey) {}
