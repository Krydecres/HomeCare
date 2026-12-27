package vn.homecare.caregiver.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.caregiver.dto.request.EkycRequest;
import vn.homecare.caregiver.dto.request.UpdateCaregiverProfileRequest;
import vn.homecare.caregiver.dto.response.CaregiverProfileResponse;
import vn.homecare.caregiver.dto.response.CaregiverPublicProfileResponse;
import vn.homecare.caregiver.dto.response.EkycResultResponse;
import vn.homecare.caregiver.dto.response.ReputationResponse;
import vn.homecare.caregiver.dto.response.VerificationDocumentResponse;
import vn.homecare.caregiver.dto.response.VerificationStatusResponse;
import vn.homecare.caregiver.dto.response.WorkHistoryResponse;
import vn.homecare.caregiver.service.CaregiverProfileService;

/** Caregiver onboarding and self-service endpoints (API-SV06-002..007, 033..034). */
@RestController
@RequestMapping("/api/v1/caregivers")
public class CaregiverProfileController {
    private final CaregiverProfileService caregiverProfileService;

    public CaregiverProfileController(CaregiverProfileService caregiverProfileService) {
        this.caregiverProfileService = caregiverProfileService;
    }

    @GetMapping("/me/profile")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public CaregiverProfileResponse getMine(@AuthenticationPrincipal Jwt jwt) {
        return caregiverProfileService.getMine(accountId(jwt));
    }

    @PutMapping("/me/profile")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public CaregiverProfileResponse updateMine(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateCaregiverProfileRequest request) {
        String partnerOrg = jwt.getClaimAsString("partnerOrgId");
        return caregiverProfileService.updateMine(
                accountId(jwt), partnerOrg == null ? null : java.util.UUID.fromString(partnerOrg), request);
    }

    @PostMapping("/me/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public VerificationDocumentResponse uploadDocument(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("docType") String docType,
            @RequestPart(value = "documentNumber", required = false) String documentNumber,
            @RequestPart(value = "issuedAt", required = false) java.time.LocalDate issuedAt,
            @RequestPart(value = "expiresAt", required = false) java.time.LocalDate expiresAt,
            @RequestPart(value = "issuingAuthority", required = false) String issuingAuthority,
            @RequestPart(value = "scopeServiceCodes", required = false) java.util.List<String> scopeServiceCodes,
            @RequestPart(value = "degreeSchool", required = false) String degreeSchool,
            @RequestPart(value = "degreeMajor", required = false) String degreeMajor,
            @RequestPart(value = "graduationYear", required = false) Integer graduationYear,
            @RequestPart(value = "backFile", required = false) MultipartFile backFile,
            @RequestPart("file") MultipartFile file) {
        return caregiverProfileService.uploadDocument(
                accountId(jwt),
                docType,
                documentNumber,
                issuedAt,
                expiresAt,
                file,
                new vn.homecare.caregiver.dto.request.ProfessionalDocumentDetails(
                        issuingAuthority, scopeServiceCodes, degreeSchool, degreeMajor, graduationYear, backFile));
    }

    @PostMapping("/me/work-histories/{workHistoryId}/evidence")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public WorkHistoryResponse uploadWorkHistoryEvidence(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable java.util.UUID workHistoryId,
            @RequestPart("evidenceType") String evidenceType,
            @RequestPart("file") MultipartFile file) {
        return caregiverProfileService.uploadWorkHistoryEvidence(accountId(jwt), workHistoryId, evidenceType, file);
    }

    @PostMapping("/me/ekyc")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public EkycResultResponse runEkyc(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody EkycRequest request) {
        return caregiverProfileService.runEkyc(accountId(jwt), request);
    }

    @GetMapping("/me/verification")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public VerificationStatusResponse getVerificationStatus(@AuthenticationPrincipal Jwt jwt) {
        return caregiverProfileService.getVerificationStatus(accountId(jwt));
    }

    @GetMapping("/{caregiverId}/public-profile")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CaregiverPublicProfileResponse getPublicProfile(
            @PathVariable java.util.UUID caregiverId,
            @RequestParam java.util.UUID bookingId,
            @AuthenticationPrincipal Jwt jwt) {
        return caregiverProfileService.getPublicProfile(accountId(jwt), bookingId, caregiverId);
    }

    @GetMapping("/me/reputation")
    @PreAuthorize("hasRole('CAREGIVER')")
    public ReputationResponse getReputation(@AuthenticationPrincipal Jwt jwt) {
        return caregiverProfileService.getReputation(accountId(jwt));
    }

    private static java.util.UUID accountId(Jwt jwt) {
        String id = jwt.getClaimAsString("accountId");
        return java.util.UUID.fromString(id == null ? jwt.getSubject() : id);
    }
}
