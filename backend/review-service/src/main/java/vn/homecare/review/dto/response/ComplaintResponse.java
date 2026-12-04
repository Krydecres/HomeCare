package vn.homecare.review.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Complaint response with SLA, responses, and off-platform strike metadata (API-SV13-003 → 005). */
public record ComplaintResponse(
        UUID id,
        UUID shiftId,
        UUID complainantAccountId,
        UUID targetCaregiverId,
        String category,
        String description,
        List<String> evidenceKeys,
        String status,
        String priority,
        Instant slaDueAt,
        Instant caregiverResponseDueAt,
        List<Map<String, Object>> responses,
        Short offPlatformStrikeNumber,
        boolean rewardVoucherEligible,
        Instant createdAt,
        Instant updatedAt) {}
