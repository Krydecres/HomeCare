package vn.homecare.caregiver.dto.response;

import java.util.UUID;

public record ReputationResponse(
        UUID caregiverId,
        int reputationScore,
        String level,
        double ratingAverage,
        int completedShifts,
        long verifiedExperienceMonths,
        boolean probation) {}
