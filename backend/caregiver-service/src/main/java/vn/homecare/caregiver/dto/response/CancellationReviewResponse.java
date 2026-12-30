package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record CancellationReviewResponse(
        UUID shiftId, UUID caregiverId, Instant cancelledAt, boolean late, String evidenceUrl, Instant waivedAt) {}
