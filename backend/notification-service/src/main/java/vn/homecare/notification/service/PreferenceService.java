package vn.homecare.notification.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.notification.dto.request.UpdateNotificationPreferencesRequest;
import vn.homecare.notification.dto.response.NotificationPreferencesResponse;
import vn.homecare.notification.entity.NotificationType;

/** Per-type on/off switches (US-11-001). SOS and safety types are always on. */
public interface PreferenceService {

    NotificationPreferencesResponse get(Jwt jwt);

    NotificationPreferencesResponse update(Jwt jwt, UpdateNotificationPreferencesRequest request);

    boolean isEnabled(UUID accountId, NotificationType type);
}
