package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CandidateSearchRequest(
        @NotNull UUID shiftId,
        @NotNull UUID serviceId,
        String serviceCode,
        @NotNull Instant startAt,
        @NotNull Instant endAt,
        @NotNull Double latitude,
        @NotNull Double longitude,
        int radiusKm,
        boolean urgent,
        List<String> requiredSkills,
        boolean requiresMedicalLicense,
        boolean probationAllowed,
        String minimumLevel,
        UUID partnerOrgId,
        int limit,
        List<UUID> blockedCaregiverIds) {}
