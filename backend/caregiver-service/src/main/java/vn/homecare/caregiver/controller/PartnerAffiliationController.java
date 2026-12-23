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
import vn.homecare.caregiver.dto.request.AffiliationSearchRequest;
import vn.homecare.caregiver.dto.request.EndAffiliationRequest;
import vn.homecare.caregiver.dto.response.StaffAffiliationResponse;
import vn.homecare.caregiver.service.StaffAffiliationService;

@RestController
@RequestMapping("/api/v1/partner/affiliations")
@PreAuthorize("hasRole('PARTNER_ORG')")
public class PartnerAffiliationController {
    private final StaffAffiliationService service;

    public PartnerAffiliationController(StaffAffiliationService service) {
        this.service = service;
    }

    @GetMapping
    public List<StaffAffiliationResponse> list(
            @AuthenticationPrincipal Jwt jwt, @ModelAttribute AffiliationSearchRequest request) {
        return service.list(partnerOrgId(jwt), request);
    }

    @PostMapping("/{id}/end")
    public StaffAffiliationResponse end(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody EndAffiliationRequest request) {
        String accountId = jwt.getClaimAsString("accountId");
        return service.end(
                partnerOrgId(jwt), UUID.fromString(accountId == null ? jwt.getSubject() : accountId), id, request);
    }

    private static UUID partnerOrgId(Jwt jwt) {
        String id = jwt.getClaimAsString("partnerOrgId");
        if (id == null)
            throw new org.springframework.security.access.AccessDeniedException("partnerOrgId claim required");
        return UUID.fromString(id);
    }
}
