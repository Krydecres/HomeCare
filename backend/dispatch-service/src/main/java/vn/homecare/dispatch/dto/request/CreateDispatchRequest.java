package vn.homecare.dispatch.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateDispatchRequest(
        @NotNull UUID shiftId,
        @NotNull UUID bookingId,
        @NotNull UUID serviceId,
        String serviceCode,
        @NotNull Instant startAt,
        @NotNull Instant endAt,
        double latitude,
        double longitude,
        boolean urgent,
        UUID partnerOrgId,
        List<String> requiredSkills,
        boolean requiresMedicalLicense,
        boolean customerAcceptsNewCaregivers,
        boolean livesAlone,
        boolean highDependency,
        List<UUID> blockedCaregiverIds,
        String wardCode) {}
