package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.UUID;

public record EkycRequest(
        UUID frontDocumentId,
        UUID backDocumentId,
        UUID selfieDocumentId,
        @NotBlank String identityNumber,
        @NotBlank String fullName,
        LocalDate dateOfBirth) {}
