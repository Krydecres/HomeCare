package vn.homecare.notification.client;

import java.util.List;
import java.util.UUID;

/**
 * Fields of customer-service {@code CareContextResponse} (API-SV05-017) that notification-service reads; any other
 * field is ignored (tolerant reader).
 */
public record CareContextView(UUID careRecipientId, boolean livesAlone, List<EmergencyContactView> emergencyContacts) {

    /** One emergency contact; {@code phone} is the only channel for people without the app (US-11-006). */
    public record EmergencyContactView(String fullName, String phone, String relationship) {}
}
