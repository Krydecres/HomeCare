package vn.homecare.carerecord.client.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Local mirror of customer-service {@code CareContextResponse} (API-SV05-017). Returned by
 * {@code GET /internal/v1/care-recipients/{id}/care-context} with {@code ROLE_SYSTEM}. */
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
        List<CareContextEmergencyContact> emergencyContacts) {

    public record CareContextEmergencyContact(
            String fullName, String phone, String relationship, short priority, boolean hasHouseKey) {}
}
