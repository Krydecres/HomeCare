package vn.homecare.caregiver.dto.response;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public record AvailabilityResponse(List<Window> windows) {
    public record Window(DayOfWeek day, LocalTime start, LocalTime end) {}
}
