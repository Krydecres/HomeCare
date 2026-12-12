package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Join the waitlist when no caregiver matches the desired slot (API-SV08-014, US-05-006). */
public record JoinWaitlistRequest(
        @NotNull UUID careRecipientId,
        @NotNull UUID careServiceId,
        @NotNull Instant desiredFrom,
        @NotNull Instant desiredTo,
        @Size(max = 10) String preferredWardCode,
        Boolean relaxGenderPreference,
        Boolean acceptNewCaregiver,
        @Size(max = 500) String notes) {}
