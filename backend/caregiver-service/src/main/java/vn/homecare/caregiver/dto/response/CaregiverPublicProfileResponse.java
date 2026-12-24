package vn.homecare.caregiver.dto.response;

import java.util.List;
import java.util.UUID;

public record CaregiverPublicProfileResponse(
        UUID id,
        String displayName,
        String portraitUrl,
        String caregiverType,
        String title,
        String level,
        double ratingAverage,
        int reviewCount,
        int completedShiftCount,
        int reputationScore,
        List<String> badges,
        List<String> verifiedSkills,
        String licenseLastFour,
        long verifiedYearsExperience) {}
