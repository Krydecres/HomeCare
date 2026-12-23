package vn.homecare.caregiver.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record VerificationDocumentResponse(
        UUID id,
        String docType,
        String status,
        String fileKey,
        String maskedDocumentNumber,
        LocalDate issuedAt,
        LocalDate expiresAt,
        String rejectReason) {}
