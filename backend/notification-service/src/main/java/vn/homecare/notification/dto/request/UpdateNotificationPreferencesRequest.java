package vn.homecare.notification.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.Map;
import vn.homecare.notification.entity.NotificationType;

/** API-SV12-003: type → enabled. Turning off a mandatory type (SOS, safety) → 400 CANNOT_DISABLE_SAFETY. */
public record UpdateNotificationPreferencesRequest(@NotNull Map<NotificationType, Boolean> preferences) {}
