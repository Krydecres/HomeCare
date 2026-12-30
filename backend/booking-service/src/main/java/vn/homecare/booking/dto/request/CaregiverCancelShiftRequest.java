package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Caregiver cancellation of an assigned shift (API-SV08-012, US-06-010). */
public record CaregiverCancelShiftRequest(
        @NotBlank @Size(max = 500) String reason,
        Boolean emergency,
        @Size(max = 500) String evidenceKey) {

    public CaregiverCancelShiftRequest(String reason, Boolean emergency) {
        this(reason, emergency, null);
    }

    public boolean isEmergency() {
        return Boolean.TRUE.equals(emergency);
    }
}
