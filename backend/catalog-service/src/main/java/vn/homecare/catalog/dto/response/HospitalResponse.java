package vn.homecare.catalog.dto.response;

import java.util.UUID;

/** Hospital directory item response (API-SV07-011, API-SV07-012, US-04-008). */
public record HospitalResponse(
        UUID id,
        String code,
        String name,
        String wardCode,
        String address,
        double latitude,
        double longitude,
        int geofenceRadiusMeters,
        String geofenceGeojson,
        String visitingHours,
        String notes,
        boolean visible) {}
