package vn.homecare.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Mark a caregiver as FAVORITE or BLOCKED (API-SV05-014, US-02-009). */
public record SetCaregiverPreferenceRequest(
        @NotBlank @Pattern(regexp = "FAVORITE|BLOCKED") String preference,
        UUID careRecipientId,
        @Size(max = 255) String reason) {}
