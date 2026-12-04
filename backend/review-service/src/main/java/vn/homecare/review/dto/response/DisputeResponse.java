package vn.homecare.review.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Dispute decision and appeal state response (API-SV13-006, US-12-005). */
public record DisputeResponse(
        UUID id,
        UUID complaintId,
        UUID shiftId,
        long amountVnd,
        String decision,
        String decisionNote,
        UUID resolvedBy,
        Instant resolvedAt,
        boolean customerAppealed,
        boolean caregiverAppealed,
        String appealNote) {}
