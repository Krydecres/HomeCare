package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.Pattern;
import java.time.Instant;

/** Query filters for caregiver shift schedule (API-SV08-009, US-07-002). */
public record ShiftSearchRequest(
        Instant from,
        Instant to,

        @Pattern(regexp = "SCHEDULED|ASSIGNED|EN_ROUTE|CHECKED_IN|CHECKED_OUT|COMPLETED|CANCELLED|NO_SHOW|REPLACED")
        String status) {}
