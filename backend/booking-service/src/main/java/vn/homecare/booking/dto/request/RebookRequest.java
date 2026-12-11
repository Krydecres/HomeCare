package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Quick rebook request reusing service/recipient from a previous booking (API-SV08-007, US-05-014). */
public record RebookRequest(
        @NotNull Instant startAt, @NotNull Instant endAt, Boolean keepSameCaregiver) {

    public boolean keepSameCaregiverOrDefault() {
        return !Boolean.FALSE.equals(keepSameCaregiver);
    }
}
