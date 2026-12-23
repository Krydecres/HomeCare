package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public record UpdateWeeklyAvailabilityRequest(@NotEmpty List<Window> windows) {
    public record Window(DayOfWeek day, LocalTime start, LocalTime end) {}
}
