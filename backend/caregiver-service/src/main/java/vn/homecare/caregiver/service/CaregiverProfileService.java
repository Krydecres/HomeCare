package vn.homecare.caregiver.service;

import java.util.UUID;
import vn.homecare.caregiver.dto.request.EkycRequest;
import vn.homecare.caregiver.dto.request.UpdateCaregiverProfileRequest;
import vn.homecare.caregiver.dto.response.CaregiverProfileResponse;
import vn.homecare.caregiver.dto.response.CaregiverPublicProfileResponse;
import vn.homecare.caregiver.dto.response.EkycResultResponse;
import vn.homecare.caregiver.dto.response.ReputationResponse;
import vn.homecare.caregiver.dto.response.VerificationDocumentResponse;
import vn.homecare.caregiver.dto.response.VerificationStatusResponse;
import vn.homecare.caregiver.dto.response.WorkHistoryResponse;

public interface CaregiverProfileService {
    CaregiverProfileResponse getMine(UUID accountId);

    UUID idByAccountId(UUID accountId);

    CaregiverProfileResponse updateMine(UUID accountId, UUID partnerOrgId, UpdateCaregiverProfileRequest request);

    WorkHistoryResponse uploadWorkHistoryEvidence(
            UUID accountId,
            UUID workHistoryId,
            String evidenceType,
            org.springframework.web.multipart.MultipartFile file);

    VerificationDocumentResponse uploadDocument(
            UUID accountId,
            String docType,
            String documentNumber,
            java.time.LocalDate issuedAt,
            java.time.LocalDate expiresAt,
            org.springframework.web.multipart.MultipartFile file);

    VerificationDocumentResponse uploadDocument(
            UUID accountId,
            String docType,
            String documentNumber,
            java.time.LocalDate issuedAt,
            java.time.LocalDate expiresAt,
            org.springframework.web.multipart.MultipartFile file,
            vn.homecare.caregiver.dto.request.ProfessionalDocumentDetails details);

    EkycResultResponse runEkyc(UUID accountId, EkycRequest request);

    VerificationStatusResponse getVerificationStatus(UUID accountId);

    CaregiverPublicProfileResponse getPublicProfile(UUID accountId, UUID bookingId, UUID caregiverId);

    ReputationResponse getReputation(UUID accountId);
}
