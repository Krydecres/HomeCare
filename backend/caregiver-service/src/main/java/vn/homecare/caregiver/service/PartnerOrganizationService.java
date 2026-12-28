package vn.homecare.caregiver.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.ChangePartnerStatusRequest;
import vn.homecare.caregiver.dto.request.CreatePartnerContractRequest;
import vn.homecare.caregiver.dto.request.CreatePartnerOrgRequest;
import vn.homecare.caregiver.dto.request.InvitePartnerApproverRequest;
import vn.homecare.caregiver.dto.request.PartnerOrgSearchRequest;
import vn.homecare.caregiver.dto.response.AffiliationContractResponse;
import vn.homecare.caregiver.dto.response.PartnerApproverResponse;
import vn.homecare.caregiver.dto.response.PartnerContractResponse;
import vn.homecare.caregiver.dto.response.PartnerOrgOptionResponse;
import vn.homecare.caregiver.dto.response.PartnerOrgResponse;
import vn.homecare.caregiver.dto.response.PartnerOrgSummaryResponse;

public interface PartnerOrganizationService {
    List<PartnerOrgOptionResponse> activeOptions();

    List<PartnerOrgSummaryResponse> search(PartnerOrgSearchRequest request);

    PartnerOrgResponse get(UUID id);

    PartnerOrgResponse create(UUID adminId, CreatePartnerOrgRequest request);

    PartnerContractResponse createContract(UUID adminId, UUID id, CreatePartnerContractRequest request);

    PartnerApproverResponse inviteApprover(UUID adminId, UUID id, InvitePartnerApproverRequest request);

    PartnerOrgResponse changeStatus(UUID adminId, UUID id, ChangePartnerStatusRequest request);

    Map<String, Object> internalStatus(UUID id);

    AffiliationContractResponse affiliationContract(UUID caregiverId);

    List<UUID> approverAccountIds(UUID partnerOrgId);
}
