package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ChangePartnerStatusRequest(
        @NotBlank String status, @NotBlank String reason) {}
