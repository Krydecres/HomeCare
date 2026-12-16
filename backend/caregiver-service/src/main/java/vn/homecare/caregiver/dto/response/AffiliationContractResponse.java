package vn.homecare.caregiver.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record AffiliationContractResponse(
        UUID caregiverId,
        UUID partnerOrgId,
        String affiliationStatus,
        Integer hospitalShareBps,
        LocalDate contractEffectiveFrom,
        LocalDate contractEffectiveTo) {}
