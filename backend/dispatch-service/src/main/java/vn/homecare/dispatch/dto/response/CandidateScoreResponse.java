package vn.homecare.dispatch.dto.response;

import java.util.List;
import java.util.UUID;

public record CandidateScoreResponse(
        UUID caregiverId,
        String caregiverType,
        String level,
        double ratingAverage,
        int reputationScore,
        double distanceKm,
        double matchScore,
        List<String> matchedSkills,
        boolean probation,
        boolean verified,
        boolean licenseValid,
        List<String> exclusionReasons,
        Double latitude,
        Double longitude) {}
