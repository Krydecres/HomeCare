package vn.homecare.caregiver.dto.response;

import java.util.List;
import java.util.UUID;

public record VerificationDetailResponse(
        UUID caregiverId,
        CaregiverProfileResponse profile,
        List<VerificationDocumentResponse> documents,
        List<VerificationCheckResponse> checks,
        List<String> checklist,
        List<WorkHistoryReviewResponse> workHistory) {}
