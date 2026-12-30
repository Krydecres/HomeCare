package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/** Create a booking from a valid quote (API-SV08-002, US-05-001, US-05-002, US-05-013, US-05-015). */
public record CreateBookingRequest(
        @NotNull UUID quoteId,
        UUID selectedCaregiverId,
        @Size(max = 1000) String notes,
        @NotNull Boolean acceptedCancellationPolicy,
        Boolean allowConcurrentDifferentService,
        @Size(max = 500) String prescriptionFileKey,
        @Size(max = 200) String prescriptionIssuedBy,
        LocalDate prescriptionValidUntil,
        UUID customerAccountId,
        Boolean nightRestAvailable,
        Boolean acceptBackupCaregiver) {

    public CreateBookingRequest(
            UUID quoteId,
            UUID selectedCaregiverId,
            String notes,
            Boolean acceptedCancellationPolicy,
            Boolean allowConcurrentDifferentService,
            String prescriptionFileKey,
            String prescriptionIssuedBy,
            LocalDate prescriptionValidUntil,
            UUID customerAccountId,
            Boolean nightRestAvailable) {
        this(
                quoteId,
                selectedCaregiverId,
                notes,
                acceptedCancellationPolicy,
                allowConcurrentDifferentService,
                prescriptionFileKey,
                prescriptionIssuedBy,
                prescriptionValidUntil,
                customerAccountId,
                nightRestAvailable,
                false);
    }

    public CreateBookingRequest(
            UUID quoteId,
            UUID selectedCaregiverId,
            String notes,
            Boolean acceptedCancellationPolicy,
            Boolean allowConcurrentDifferentService,
            String prescriptionFileKey,
            String prescriptionIssuedBy,
            LocalDate prescriptionValidUntil,
            UUID customerAccountId) {
        this(
                quoteId,
                selectedCaregiverId,
                notes,
                acceptedCancellationPolicy,
                allowConcurrentDifferentService,
                prescriptionFileKey,
                prescriptionIssuedBy,
                prescriptionValidUntil,
                customerAccountId,
                null,
                false);
    }
}
