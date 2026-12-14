package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Caregiver .ics calendar feed token metadata (raw secret path only returned upon creation, US-07-007). */
public record CalendarFeedTokenResponse(UUID id, String feedPath, Instant createdAt, Instant revokedAt) {}
