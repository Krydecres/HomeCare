package vn.homecare.customer.dto.response;

import java.util.UUID;

/** Care address response (API-SV05-008, API-SV05-009, US-02-003, US-02-012). */
public record CareAddressResponse(
        UUID id,
        UUID careRecipientId,
        String locationType,
        String provinceCode,
        String provinceName,
        String wardCode,
        String wardName,
        String addressLine,
        Double latitude,
        Double longitude,
        String entranceNotes,
        boolean hasPets,
        boolean hasIndoorCamera,
        boolean hasCohabitants,
        UUID hospitalId,
        String hospitalName,
        String department,
        String floor,
        String room,
        String bed,
        String accessNotes,
        boolean requiresWardRegistration,
        boolean serviceAreaActive,
        String serviceAreaWarning,
        boolean defaultAddress) {}
