package vn.homecare.review.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Moderation queue item for Admin review moderation (API-SV13-007, WF-A-09, US-12-006). */
public record ReviewModerationItemResponse(
        UUID id,
        UUID shiftId,
        String reviewerDisplayMasked,
        String targetType,
        UUID targetId,
        short rating,
        String comment,
        String status,
        boolean reportedByCaregiver,
        String reportReason,
        boolean anomalyFlagged,
        String moderationNote,
        Instant createdAt) {}
