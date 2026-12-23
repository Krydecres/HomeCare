package vn.homecare.caregiver.dto.response;

import java.time.Instant;

public record UrgentAvailabilityResponse(
        boolean enabled, Instant enabledUntil, Instant lastSeenAt, boolean locationPermissionRequired) {}
