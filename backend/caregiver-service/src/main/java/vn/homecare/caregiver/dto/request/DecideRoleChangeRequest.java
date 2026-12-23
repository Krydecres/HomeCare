package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotNull;

public record DecideRoleChangeRequest(@NotNull Boolean approved, String reason) {}
