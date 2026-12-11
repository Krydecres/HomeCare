package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Reschedule a shift to a new time slot (API-SV08-006, US-05-009). */
public record RescheduleBookingRequest(
        UUID shiftId,
        @NotNull Instant newStartAt,
        @NotNull Instant newEndAt,
        Boolean keepSameCaregiver,
        @Size(max = 500) String reason) {

    public boolean keepSameCaregiverOrDefault() {
        return !Boolean.FALSE.equals(keepSameCaregiver);
    }
}
