package vn.homecare.catalog.dto.response;

import java.util.List;
import java.util.UUID;

/** Full care service details, pricing tiers, surcharges, and packages (API-SV07-002, 003, 004, US-04-001, 002). */
public record CareServiceDetailResponse(
        UUID id,
        String code,
        String name,
        String category,
        boolean requiresMedical,
        boolean requiresPrescription,
        String staffType,
        String minLevel,
        List<String> requiredSkills,
        List<String> includedTasks,
        List<String> excludedTasks,
        String suppliesPreparedBy,
        int minDurationHours,
        int requiredStaffCount,
        List<String> allowedWardCodes,
        String description,
        boolean visible,
        List<ServicePriceResponse> prices,
        List<SurchargeResponse> surcharges,
        List<ServicePackageResponse> packages) {}
