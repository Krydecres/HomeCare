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
import vn.homecare.caregiver.dto.response.CandidateResponse;
import vn.homecare.caregiver.service.CandidateSearchService;
import vn.homecare.caregiver.service.CaregiverProfileService;
@RestController
public class InternalCaregiverController {
    private final CandidateSearchService candidateSearchService;
    private final CaregiverProfileService caregiverProfileService;
    public InternalCaregiverController(CandidateSearchService candidateSearchService,
            CaregiverProfileService caregiverProfileService) {
        this.candidateSearchService = candidateSearchService;
        this.caregiverProfileService = caregiverProfileService;
    }
    @PostMapping("/internal/v1/caregivers/candidates/search")
    @PreAuthorize("hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'dispatch-service'")
    public List<CandidateResponse> search(@RequestBody CandidateSearchRequest request) {
        return candidateSearchService.search(request);
    }
    @GetMapping("/internal/v1/caregivers/accounts/{accountId}/id")
    @PreAuthorize("hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'dispatch-service'")
    public UUID caregiverIdForAccount(@PathVariable UUID accountId) { return caregiverProfileService.idByAccountId(accountId); }
}
