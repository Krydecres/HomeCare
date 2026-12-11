package vn.homecare.booking.client;

import java.time.Instant;
import java.util.UUID;

/** Response payload from catalog-service internal service-area lookup ({@code GET /internal/v1/service-areas/{wardCode}}). */
public record ServiceAreaView(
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
