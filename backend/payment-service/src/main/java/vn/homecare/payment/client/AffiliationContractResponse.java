package vn.homecare.payment.client;

import java.util.UUID;

/** Caregiver partner-hospital contract snapshot from caregiver-service API-SV06-037 (US-10-003, US-10-015). */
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
