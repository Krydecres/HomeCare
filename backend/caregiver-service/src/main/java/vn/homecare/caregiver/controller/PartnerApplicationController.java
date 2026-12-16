package vn.homecare.caregiver.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.request.ApproveStaffRequest;
import vn.homecare.caregiver.dto.request.PartnerApplicationSearchRequest;
import vn.homecare.caregiver.dto.request.RejectStaffRequest;
import vn.homecare.caregiver.dto.response.PartnerApplicationResponse;
import vn.homecare.caregiver.dto.response.StaffAffiliationResponse;
import vn.homecare.caregiver.service.PartnerApprovalService;

@RestController
@RequestMapping("/api/v1/partner/applications")
public class PartnerApplicationController {
    private final PartnerApprovalService partnerApprovalService;

    public PartnerApplicationController(PartnerApprovalService partnerApprovalService) {
        this.partnerApprovalService = partnerApprovalService;
    }

    @GetMapping
    @PreAuthorize("hasRole('PARTNER_ORG')")
    public List<PartnerApplicationResponse> list(
            @AuthenticationPrincipal Jwt jwt, @ModelAttribute PartnerApplicationSearchRequest request) {
        return partnerApprovalService.applications(partnerOrgId(jwt), request);
    }

    @PostMapping("/{caregiverId}/approve")
    @PreAuthorize("hasRole('PARTNER_ORG')")
    public StaffAffiliationResponse approve(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID caregiverId,
            @Valid @RequestBody ApproveStaffRequest request) {
        return partnerApprovalService.approve(partnerOrgId(jwt), accountId(jwt), caregiverId, request);
    }

    @PostMapping("/{caregiverId}/reject")
    @PreAuthorize("hasRole('PARTNER_ORG')")
    public PartnerApplicationResponse reject(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID caregiverId,
            @Valid @RequestBody RejectStaffRequest request) {
        return partnerApprovalService.reject(partnerOrgId(jwt), accountId(jwt), caregiverId, request);
    }

    private static UUID accountId(Jwt jwt) {
        String id = jwt.getClaimAsString("accountId");
        return UUID.fromString(id == null ? jwt.getSubject() : id);
    }

    private static UUID partnerOrgId(Jwt jwt) {
        String id = jwt.getClaimAsString("partnerOrgId");
        if (id == null)
            throw new org.springframework.security.access.AccessDeniedException("partnerOrgId claim required");
        return UUID.fromString(id);
    }
}
