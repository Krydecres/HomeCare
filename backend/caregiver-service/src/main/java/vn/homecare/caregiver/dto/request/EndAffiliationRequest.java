package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;

public record EndAffiliationRequest(
        @NotBlank String reason, boolean caregiverRequested, boolean confirmFutureShiftImpact) {}
