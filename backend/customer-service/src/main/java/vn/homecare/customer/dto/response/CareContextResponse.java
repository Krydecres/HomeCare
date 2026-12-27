package vn.homecare.customer.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Internal care context for booking, dispatch, care-record, incident, and notification services (API-SV05-017).
 * Field names {@code careRecipientId}, {@code livesAlone}, and {@code emergencyContacts[{fullName, phone, relationship}]}
 * match notification-service {@code CareContextView} (OQ-046).
 */
public record CareContextResponse(
        UUID careRecipientId,
        UUID ownerCustomerId,
        UUID customerAccountId,
        String fullName,
        String recipientType,
        String mobilityLevel,
        String cognitiveStatus,
        String dependencyLevel,
        boolean livesAlone,
        boolean requiresTwoCaregivers,
        boolean careConsentGranted,
        boolean infectiousPpeRequired,
        String allergiesSummary,
        List<String> riskFlags,
        String locationType,
        String wardCode,
        Double latitude,
        Double longitude,
        boolean hasIndoorCamera,
        UUID hospitalId,
        String hospitalName,
        String department,
        String room,
        String bed,
        Map<String, Object> matchingPreferences,
        List<CareContextEmergencyContact> emergencyContacts,
        LocalDate dateOfBirth,
        String gender,
        boolean hasPets) {

    public record CareContextEmergencyContact(
            String fullName, String phone, String relationship, short priority, boolean hasHouseKey) {}
}
