package vn.homecare.notification.service;

import java.util.UUID;
import vn.homecare.notification.dto.response.EmergencyLinkResponse;

/** SMS with a one-time 24 h link for emergency contacts who have no app (US-11-006). */
public interface EmergencyLinkService {

    /**
     * Texts every emergency contact of the care recipient. {@code onlyIfLivesAlone} = no-show case. Returns the number
     * of SMS sent.
     */
    int alertEmergencyContacts(UUID careRecipientId, String reason, boolean onlyIfLivesAlone);

    /** Opens a link once; 404 EMERGENCY_LINK_INVALID when unknown, used or expired. */
    EmergencyLinkResponse open(String token);
}
