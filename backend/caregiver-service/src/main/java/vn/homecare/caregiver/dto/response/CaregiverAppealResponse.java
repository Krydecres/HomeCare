package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

public record CaregiverAppealResponse(
        UUID id, String status, Instant submittedAt, Instant decidedAt, String decisionNote) {}
