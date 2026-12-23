package vn.homecare.caregiver.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.request.ChangePartnerStatusRequest;
import vn.homecare.caregiver.dto.request.CreatePartnerContractRequest;
import vn.homecare.caregiver.dto.request.CreatePartnerOrgRequest;
import vn.homecare.caregiver.dto.request.InvitePartnerApproverRequest;
import vn.homecare.caregiver.dto.request.PartnerOrgSearchRequest;
import vn.homecare.caregiver.dto.response.PartnerApproverResponse;
import vn.homecare.caregiver.dto.response.PartnerContractResponse;
import vn.homecare.caregiver.dto.response.PartnerOrgResponse;
import vn.homecare.caregiver.dto.response.PartnerOrgSummaryResponse;
import vn.homecare.caregiver.service.PartnerOrganizationService;

@RestController
@RequestMapping("/api/v1/admin/partner-orgs")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPartnerOrgController {
    private final PartnerOrganizationService service;

    public AdminPartnerOrgController(PartnerOrganizationService service) {
        this.service = service;
    }

    @GetMapping
    public List<PartnerOrgSummaryResponse> search(@ModelAttribute PartnerOrgSearchRequest request) {
        return service.search(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PartnerOrgResponse create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatePartnerOrgRequest request) {
        return service.create(accountId(jwt), request);
    }

    @GetMapping("/{id}")
    public PartnerOrgResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/{id}/contracts")
    @ResponseStatus(HttpStatus.CREATED)
    public PartnerContractResponse createContract(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody CreatePartnerContractRequest request) {
        return service.createContract(accountId(jwt), id, request);
    }

    @PostMapping("/{id}/approvers")
    @ResponseStatus(HttpStatus.CREATED)
    public PartnerApproverResponse inviteApprover(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody InvitePartnerApproverRequest request) {
        return service.inviteApprover(accountId(jwt), id, request);
    }

    @PostMapping("/{id}/status")
    public PartnerOrgResponse changeStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ChangePartnerStatusRequest request) {
        return service.changeStatus(accountId(jwt), id, request);
    }

    private static UUID accountId(Jwt jwt) {
        String id = jwt.getClaimAsString("accountId");
        return UUID.fromString(id == null ? jwt.getSubject() : id);
    }
}
