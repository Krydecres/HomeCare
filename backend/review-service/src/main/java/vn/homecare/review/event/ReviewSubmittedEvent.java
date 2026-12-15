package vn.homecare.review.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload for routing key {@code review.submitted} (NM-0095, US-12-001). Includes {@code targetType}, {@code targetId},
 * and {@code rating} expected by report-service / caregiver-service.
 */
public record ReviewSubmittedEvent(
        UUID reviewId,
        UUID shiftId,
        String targetType,
        UUID targetId,
        int rating,
        boolean published,
        Instant submittedAt) {}
