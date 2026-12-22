package vn.homecare.caregiver.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.AffiliationSearchRequest;
import vn.homecare.caregiver.dto.request.EndAffiliationRequest;
import vn.homecare.caregiver.dto.response.StaffAffiliationResponse;

public interface StaffAffiliationService {
    List<StaffAffiliationResponse> list(UUID partnerOrgId, AffiliationSearchRequest request);

    StaffAffiliationResponse end(UUID partnerOrgId, UUID actorId, UUID affiliationId, EndAffiliationRequest request);
}
