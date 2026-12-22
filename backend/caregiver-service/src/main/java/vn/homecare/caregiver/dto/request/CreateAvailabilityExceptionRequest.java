package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public record CreateAvailabilityExceptionRequest(
        @NotNull LocalDate date,
        LocalTime start,
        LocalTime end,
        @NotNull String type) {}
