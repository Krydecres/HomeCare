package vn.homecare.notification.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.notification.dto.request.UpdateNotificationPreferencesRequest;
import vn.homecare.notification.dto.response.NotificationPreferencesResponse;
import vn.homecare.notification.service.PreferenceService;

/** API-SV12-003 / 018 (US-11-001): own switches; SOS and safety cannot be turned off. */
@RestController
@RequestMapping("/api/v1/notification-preferences")
@PreAuthorize("isAuthenticated()")
public class NotificationPreferenceController {

    private final PreferenceService preferenceService;

    public NotificationPreferenceController(PreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public NotificationPreferencesResponse getPreferences(@AuthenticationPrincipal Jwt jwt) {
        return preferenceService.get(jwt);
    }

    @PutMapping
    @PreAuthorize("isAuthenticated()")
    public NotificationPreferencesResponse updatePreferences(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateNotificationPreferencesRequest request) {
        return preferenceService.update(jwt, request);
    }
}
