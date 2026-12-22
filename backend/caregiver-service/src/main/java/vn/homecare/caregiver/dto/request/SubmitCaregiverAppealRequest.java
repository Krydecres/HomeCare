package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;

public record SubmitCaregiverAppealRequest(@NotBlank String reason, String evidenceFileKey) {}
