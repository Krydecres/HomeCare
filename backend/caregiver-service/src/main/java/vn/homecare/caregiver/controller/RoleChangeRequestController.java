package vn.homecare.caregiver.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.request.CreateRoleChangeRequest;
import vn.homecare.caregiver.dto.request.DecideRoleChangeRequest;
import vn.homecare.caregiver.dto.response.RoleChangeRequestResponse;
import vn.homecare.caregiver.service.RoleChangeService;

@RestController
public class RoleChangeRequestController {
    private final RoleChangeService roleChangeService;

    public RoleChangeRequestController(RoleChangeService roleChangeService) {
        this.roleChangeService = roleChangeService;
    }

    @PostMapping("/api/v1/caregivers/me/role-change-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CAREGIVER')")
    public RoleChangeRequestResponse create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateRoleChangeRequest request) {
        return roleChangeService.create(accountId(jwt), request);
    }

    @GetMapping("/api/v1/caregivers/me/role-change-requests")
    @PreAuthorize("hasRole('CAREGIVER')")
    public List<RoleChangeRequestResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return roleChangeService.mine(accountId(jwt));
    }

    @GetMapping("/api/v1/partner/role-change-requests")
    @PreAuthorize("hasRole('PARTNER_ORG')")
    public List<RoleChangeRequestResponse> partnerQueue(@AuthenticationPrincipal Jwt jwt) {
        return roleChangeService.forPartner(partnerOrgId(jwt));
    }

    @PostMapping("/api/v1/partner/role-change-requests/{id}/decision")
    @PreAuthorize("hasRole('PARTNER_ORG')")
    public RoleChangeRequestResponse decide(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody DecideRoleChangeRequest request) {
        return roleChangeService.decide(partnerOrgId(jwt), accountId(jwt), id, request);
    }

    private static UUID accountId(Jwt jwt) {
        String id = jwt.getClaimAsString("accountId");
        return UUID.fromString(id == null ? jwt.getSubject() : id);
    }

    private static UUID partnerOrgId(Jwt jwt) {
        String id = jwt.getClaimAsString("partnerOrgId");
        if (id == null)
            throw new vn.homecare.common.exception.BusinessException(
                    HttpStatus.FORBIDDEN, "PARTNER_ORG_CLAIM_REQUIRED", "Thiếu thông tin cơ sở đối tác.");
        return UUID.fromString(id);
    }
}
