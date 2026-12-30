package vn.homecare.caregiver.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.request.CandidateSearchRequest;
import vn.homecare.caregiver.dto.response.AffiliationContractResponse;
import vn.homecare.caregiver.dto.response.CandidateAssessmentResponse;
import vn.homecare.caregiver.dto.response.CandidateResponse;
import vn.homecare.caregiver.service.CandidateSearchService;
import vn.homecare.caregiver.service.CaregiverCancellationService;
import vn.homecare.caregiver.service.CaregiverProfileService;
import vn.homecare.caregiver.service.PartnerOrganizationService;

@RestController
public class InternalCaregiverController {
    private final CandidateSearchService candidateSearchService;
    private final CaregiverProfileService caregiverProfileService;
    private final PartnerOrganizationService partnerOrganizationService;
    private final CaregiverCancellationService cancellationService;

    public InternalCaregiverController(
            CandidateSearchService candidateSearchService,
            CaregiverProfileService caregiverProfileService,
            PartnerOrganizationService partnerOrganizationService,
            CaregiverCancellationService cancellationService) {
        this.candidateSearchService = candidateSearchService;
        this.caregiverProfileService = caregiverProfileService;
        this.partnerOrganizationService = partnerOrganizationService;
        this.cancellationService = cancellationService;
    }

    @PostMapping("/internal/v1/caregivers/candidates/search")
    @PreAuthorize("hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'dispatch-service'")
    public List<CandidateResponse> search(@RequestBody CandidateSearchRequest request) {
        return candidateSearchService.search(request);
    }

    @PostMapping("/internal/v1/caregivers/candidates/assess")
    @PreAuthorize("hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'dispatch-service'")
    public List<CandidateAssessmentResponse> assess(@RequestBody CandidateSearchRequest request) {
        return candidateSearchService.assess(request);
    }

    @GetMapping("/internal/v1/caregivers/accounts/{accountId}/id")
    @PreAuthorize(
            "hasRole('SYSTEM') and {'dispatch-service', 'care-record-service', 'incident-service', 'payment-service'}.contains(authentication.token.getClaimAsString('azp'))")
    public UUID caregiverIdForAccount(@PathVariable UUID accountId) {
        return caregiverProfileService.idByAccountId(accountId);
    }

    @GetMapping("/internal/v1/caregivers/accounts/{accountId}/receiving-eligibility")
    @PreAuthorize("hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'dispatch-service'")
    public boolean receivingEligibility(@PathVariable UUID accountId) {
        return cancellationService.canReceive(accountId);
    }

    @GetMapping("/internal/v1/caregivers/{id}/affiliation")
    @PreAuthorize("hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'payment-service'")
    public AffiliationContractResponse affiliation(@PathVariable UUID id) {
        return partnerOrganizationService.affiliationContract(id);
    }

    @GetMapping("/internal/v1/partners/{partnerOrgId}/approver-accounts")
    @PreAuthorize("hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'dispatch-service'")
    public List<UUID> partnerApproverAccountIds(@PathVariable UUID partnerOrgId) {
        return partnerOrganizationService.approverAccountIds(partnerOrgId);
    }
}
