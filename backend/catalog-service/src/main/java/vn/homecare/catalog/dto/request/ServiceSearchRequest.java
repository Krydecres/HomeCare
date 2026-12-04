package vn.homecare.catalog.dto.request;

/** Query filter for listing care services (API-SV07-001, US-04-002). */
public record ServiceSearchRequest(String category, String wardCode, Boolean requiresMedical) {}
