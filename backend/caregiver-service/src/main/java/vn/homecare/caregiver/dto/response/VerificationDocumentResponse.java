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
        String rejectReason,
        String backFileUrl,
        String issuingAuthority,
        java.util.List<String> scopeServiceCodes,
        String degreeSchool,
        String degreeMajor,
        Integer graduationYear) {
    public VerificationDocumentResponse(
            UUID id,
            String docType,
            String status,
            String fileKey,
            String maskedDocumentNumber,
            LocalDate issuedAt,
            LocalDate expiresAt,
            String rejectReason) {
        this(
                id,
                docType,
                status,
                fileKey,
                maskedDocumentNumber,
                issuedAt,
                expiresAt,
                rejectReason,
                null,
                null,
                null,
                null,
                null,
                null);
    }
}
