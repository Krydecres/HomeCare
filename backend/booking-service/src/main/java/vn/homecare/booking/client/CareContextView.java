package vn.homecare.booking.client;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Response payload from customer-service API-SV05-017 ({@code GET /internal/v1/care-recipients/{id}/care-context}). */
public record CareContextView(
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
        List<CareContextEmergencyContactView> emergencyContacts) {

    public record CareContextEmergencyContactView(
            String fullName, String phone, String relationship, short priority, boolean hasHouseKey) {}
}
