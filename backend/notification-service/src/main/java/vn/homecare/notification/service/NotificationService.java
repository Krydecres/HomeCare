package vn.homecare.notification.service;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.JsonNode;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.notification.dto.request.NotificationSearchRequest;
import vn.homecare.notification.dto.request.NotifyCommand;
import vn.homecare.notification.dto.response.NotificationResponse;
import vn.homecare.notification.dto.response.UnreadCountResponse;

/** Notification center and fan-out of business events to people (US-11-001, US-11-007). */
public interface NotificationService {

    Page<NotificationResponse> search(Jwt jwt, NotificationSearchRequest request);

    UnreadCountResponse unreadCount(Jwt jwt);

    void markRead(Jwt jwt, UUID notificationId);

    void markAllRead(Jwt jwt);

    /** Stores the notification and queues its channels; empty when the user turned this type off or it is a duplicate. */
    Optional<UUID> notify(NotifyCommand command);

    /** Event from homecare.events → notifications (only reacts, never decides business rules – SV12). */
    void handleEvent(EventEnvelope<JsonNode> event);
}
