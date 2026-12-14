package vn.homecare.catalog.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Upsert a service area or trigger emergency suspension (API-SV07-010, US-04-004, US-13-008). */
public record UpsertServiceAreaRequest(
        @NotBlank @Size(max = 10) String provinceCode,
        @NotBlank @Size(max = 100) String provinceName,
        @NotBlank @Size(max = 100) String name,

        @NotBlank @Pattern(regexp = "ACTIVE|COMING_SOON|SUSPENDED")
        String status,

        Double centerLat,
        Double centerLng,
        @Min(500) @Max(100000) int radiusMeters,
        String boundaryGeojson,
        @Size(max = 1000) String suspensionReason,
        Instant suspendedUntil,
        boolean emergencySuspension) {}
