package vn.homecare.caregiver.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record PartnerOrgResponse(
        UUID id,
        String name,
        String taxCode,
        String licenseNumber,
        LocalDate licenseExpiresAt,
        String address,
        Double latitude,
        Double longitude,
        String status,
        String contactName,
        String contactPhoneMasked,
        String bankAccountMasked) {}
