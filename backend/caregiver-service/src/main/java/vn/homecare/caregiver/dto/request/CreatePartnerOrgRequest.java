package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreatePartnerOrgRequest(
        @NotBlank String name,
        @NotBlank String taxCode,
        String licenseNumber,
        String licenseFileKey,
        String licenseExpiresAt,
        @NotBlank String address,
        Double latitude,
        Double longitude,
        String contactName,
        String contactPhone,
        String bankAccount) {}
