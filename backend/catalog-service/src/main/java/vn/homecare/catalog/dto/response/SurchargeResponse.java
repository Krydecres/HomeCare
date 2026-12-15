package vn.homecare.catalog.dto.response;

import java.util.Map;
import java.util.UUID;

/** Surcharge configuration response (API-SV07-006, US-04-003). */
public record SurchargeResponse(
        UUID id, String surchargeType, int rateBps, long flatAmountVnd, Map<String, Object> rule, boolean active) {}
