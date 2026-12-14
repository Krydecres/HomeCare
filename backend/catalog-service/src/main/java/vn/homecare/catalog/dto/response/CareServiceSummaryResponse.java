package vn.homecare.catalog.dto.response;

import java.util.List;
import java.util.UUID;

/** Summary card item for care service listing (API-SV07-001, US-04-002). */
public record CareServiceSummaryResponse(
        UUID id,
        String code,
        String name,
        String category,
        boolean requiresMedical,
        boolean requiresPrescription,
        String staffType,
        String minLevel,
        int minDurationHours,
        int requiredStaffCount,
        long startingPriceVnd,
        String startingPriceUnit,
        List<String> allowedWardCodes,
        String description,
        boolean visible) {}
