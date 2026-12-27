package vn.homecare.caregiver.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CaregiverProfileResponse(
        UUID id,
        String fullName,
        LocalDate dateOfBirth,
        String gender,
        String title,
        String portraitKey,
        String caregiverType,
        String status,
        String level,
        double ratingAverage,
        int reputationScore,
        UUID partnerOrgId,
        boolean probation,
        List<String> skills,
        List<String> languages,
        List<WorkHistoryResponse> workHistory,
        Map<String, String> skillSources) {}
