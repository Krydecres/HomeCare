package vn.homecare.notification.dto.request;

import java.util.Map;
import java.util.UUID;
import vn.homecare.notification.entity.NotificationType;

/**
 * Internal command "tell this account this": {@code variables} fill the template placeholders; {@code sourceEventId}
 * makes a redelivered event idempotent (US-11-007).
 */
public record NotifyCommand(
        UUID accountId, NotificationType type, Map<String, String> variables, String deepLink, UUID sourceEventId) {}
