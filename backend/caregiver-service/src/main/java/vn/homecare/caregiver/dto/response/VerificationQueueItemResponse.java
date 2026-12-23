package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record VerificationQueueItemResponse(
        UUID caregiverId,
        String displayName,
        String caregiverType,
        String status,
        Instant submittedAt,
        long waitingBusinessDays) {}
