package vn.homecare.review.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Public or internal review response (API-SV13-001, 002, 008, US-12-001, 002, 006). */
public record ReviewResponse(
        UUID id,
        UUID shiftId,
        String reviewerDisplayMasked,
        String targetType,
        UUID targetId,
        short rating,
        Short punctualityRating,
        Short skillRating,
        Short attitudeRating,
        Short hygieneRating,
        List<String> lowRatingReasons,
        boolean conditionMismatch,
        List<String> safetyFlags,
        String comment,
        String status,
        boolean suggestComplaint,
        Instant createdAt,
        Instant updatedAt) {}
