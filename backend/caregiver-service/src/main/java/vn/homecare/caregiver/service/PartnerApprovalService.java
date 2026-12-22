package vn.homecare.caregiver.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.ApproveStaffRequest;
import vn.homecare.caregiver.dto.request.PartnerApplicationSearchRequest;
import vn.homecare.caregiver.dto.request.RejectStaffRequest;
import vn.homecare.caregiver.dto.response.PartnerApplicationResponse;
import vn.homecare.caregiver.dto.response.StaffAffiliationResponse;

public interface PartnerApprovalService {
    List<PartnerApplicationResponse> applications(UUID partnerOrgId, PartnerApplicationSearchRequest request);

    StaffAffiliationResponse approve(UUID partnerOrgId, UUID approverId, UUID caregiverId, ApproveStaffRequest request);

    PartnerApplicationResponse reject(UUID partnerOrgId, UUID approverId, UUID caregiverId, RejectStaffRequest request);
}
