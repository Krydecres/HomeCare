package vn.homecare.notification.dto.response;

import java.util.List;

/** API-SV12-003 response: every type with its switch; {@code locked} ones (SOS, safety) cannot be turned off. */
public record NotificationPreferencesResponse(List<PreferenceItem> items) {

    public record PreferenceItem(String type, boolean enabled, boolean locked) {}
}
