package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;

public record DecideCaregiverAppealRequest(
        boolean approved, @NotBlank String note) {}
