package vn.homecare.review.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Caregiver or dispatcher response to an open complaint (API-SV13-005, US-12-004, US-12-005). */
public record RespondComplaintRequest(
        @NotBlank @Size(max = 2000) String message, List<String> attachmentKeys) {}
