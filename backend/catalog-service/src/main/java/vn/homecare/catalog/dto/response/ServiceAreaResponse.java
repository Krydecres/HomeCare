package vn.homecare.catalog.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Service area status and boundary response (API-SV07-009, API-SV07-010, US-04-004, US-13-008). */
public record ServiceAreaResponse(
        UUID id,
        String wardCode,
        String provinceCode,
        String provinceName,
        String name,
        String status,
        Double centerLat,
        Double centerLng,
        int radiusMeters,
        String boundaryGeojson,
        String suspensionReason,
        Instant suspendedUntil,
        boolean emergencySuspension,
        long waitlistCount) {}
