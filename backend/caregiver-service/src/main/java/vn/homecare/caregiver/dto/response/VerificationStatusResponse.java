package vn.homecare.caregiver.dto.response;

import java.util.List;
import java.util.UUID;

public record VerificationStatusResponse(
        UUID caregiverId,
        String status,
        List<String> missingItems,
        List<VerificationDocumentResponse> documents,
        boolean partnerApprovalRequired) {}
