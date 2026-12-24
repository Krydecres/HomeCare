package vn.homecare.caregiver.dto.response;

import java.util.List;
import java.util.UUID;

public record CandidateResponse(
        UUID caregiverId,
        UUID caregiverAccountId,
        String caregiverType,
        String level,
        UUID partnerOrgId,
        double ratingAverage,
        int reputationScore,
        double distanceKm,
        double matchScore,
        List<String> matchedSkills,
        boolean probation,
        boolean verified,
        boolean licenseValid,
        Double latitude,
        Double longitude) {}
