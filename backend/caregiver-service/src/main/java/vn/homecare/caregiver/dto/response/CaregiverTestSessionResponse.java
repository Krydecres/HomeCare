package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CaregiverTestSessionResponse(
        UUID sessionId, String testCode, Instant expiresAt, List<CaregiverTestQuestionResponse> questions) {}
