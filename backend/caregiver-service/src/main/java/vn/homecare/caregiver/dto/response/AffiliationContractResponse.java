package vn.homecare.caregiver.dto.response;

import java.util.UUID;

public record AffiliationContractResponse(
        UUID caregiverId,
        UUID caregiverAccountId,
        String caregiverFullName,
        String caregiverLevel,
        UUID partnerOrgId,
        String partnerOrgName,
        Integer partnerShareBps,
        boolean ekycVerified,
        boolean fraudSuspended) {}
