package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record UploadVerificationDocumentRequest(
        @NotNull String docType,
        @NotBlank String fileKey,
        String documentNumber,
        LocalDate issuedAt,
        LocalDate expiresAt) {}
