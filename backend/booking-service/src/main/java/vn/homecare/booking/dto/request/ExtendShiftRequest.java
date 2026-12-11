package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Request on-the-spot shift extension in 30-minute increments (API-SV08-011, US-05-010). */
public record ExtendShiftRequest(@NotNull @Min(30) @Max(660) Integer additionalMinutes, Boolean caregiverAccepted) {

    public boolean isCaregiverAccepted() {
        return !Boolean.FALSE.equals(caregiverAccepted);
    }
}
