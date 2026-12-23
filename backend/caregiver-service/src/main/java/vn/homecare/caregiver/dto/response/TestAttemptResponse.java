package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TestAttemptResponse(
        UUID id,
        String testCode,
        double score,
        boolean passed,
        Instant takenAt,
        Instant retryAfter,
        List<String> badges) {}
