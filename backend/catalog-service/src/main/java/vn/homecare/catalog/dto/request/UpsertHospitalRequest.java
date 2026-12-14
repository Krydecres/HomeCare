package vn.homecare.catalog.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Create or update a hospital in the inpatient sitting directory (API-SV07-012, US-04-008). */
public record UpsertHospitalRequest(
        UUID id,
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 10) String wardCode,
        @NotBlank @Size(max = 255) String address,
        @DecimalMin("-90.0") @DecimalMax("90.0") double latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") double longitude,
        @Min(50) @Max(2000) int geofenceRadiusMeters,
        String geofenceGeojson,
        @Size(max = 100) String visitingHours,
        @Size(max = 1000) String notes,
        boolean visible) {}
