package vn.homecare.caregiver.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AvailabilityExceptionResponse(UUID id, LocalDate date, LocalTime start, LocalTime end, String type) {}
