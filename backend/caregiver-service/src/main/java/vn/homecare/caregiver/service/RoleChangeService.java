package vn.homecare.caregiver.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.CreateRoleChangeRequest;
import vn.homecare.caregiver.dto.request.DecideRoleChangeRequest;
import vn.homecare.caregiver.dto.response.RoleChangeRequestResponse;

public interface RoleChangeService {
    RoleChangeRequestResponse create(UUID accountId, CreateRoleChangeRequest request);

    List<RoleChangeRequestResponse> mine(UUID accountId);

    List<RoleChangeRequestResponse> forPartner(UUID partnerOrgId);

    RoleChangeRequestResponse decide(
            UUID partnerOrgId, UUID approverId, UUID requestId, DecideRoleChangeRequest request);
}
