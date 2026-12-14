package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Upload or attach a doctor's medical order / prescription to a booking (API-SV08-008, US-05-015). */
public record UploadPrescriptionRequest(
        @NotBlank @Size(max = 500) String fileKey,
        @NotBlank @Size(max = 100) String contentType,
        @NotBlank @Size(max = 200) String issuedBy,
        @Size(max = 200) String facilityName,
        @NotNull LocalDate issuedDate,
        @NotNull LocalDate validUntil,
        @Size(max = 1000) String summary) {}
