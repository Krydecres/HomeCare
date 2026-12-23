package vn.homecare.caregiver.dto.response;

import java.util.List;
import java.util.UUID;

public record CaregiverPublicProfileResponse(
        UUID id,
        String displayName,
        String caregiverType,
        String title,
        String level,
        double ratingAverage,
        int reputationScore,
        List<String> badges,
        String licenseLastFour) {}
