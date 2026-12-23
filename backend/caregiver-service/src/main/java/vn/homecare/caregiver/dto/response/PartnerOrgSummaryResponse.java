package vn.homecare.caregiver.dto.response;

import java.util.UUID;

public record PartnerOrgSummaryResponse(
        UUID id, String name, String taxCode, String status, String address, long activeCaregivers) {}
