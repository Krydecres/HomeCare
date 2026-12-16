package vn.homecare.dispatch.dto.request;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CandidateSearchRequest(
        UUID shiftId,
        UUID serviceId,
        String serviceCode,
        Instant startAt,
        Instant endAt,
        double latitude,
        double longitude,
        int radiusKm,
        boolean urgent,
        List<String> requiredSkills,
        boolean requiresMedicalLicense,
        boolean probationAllowed,
        String minimumLevel,
        UUID partnerOrgId,
        int limit,
        List<UUID> blockedCaregiverIds) {}
