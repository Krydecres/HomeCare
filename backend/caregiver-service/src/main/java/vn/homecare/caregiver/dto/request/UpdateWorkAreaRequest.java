package vn.homecare.caregiver.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record UpdateWorkAreaRequest(
        @NotNull Double latitude,
        @NotNull Double longitude,
        @Min(2) @Max(30) int radiusKm,
        List<UUID> serviceIds) {}
