package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RejectStaffRequest(@NotBlank String reason) {}
