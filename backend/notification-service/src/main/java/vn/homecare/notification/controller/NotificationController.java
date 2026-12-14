package vn.homecare.notification.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.notification.dto.request.NotificationSearchRequest;
import vn.homecare.notification.dto.response.NotificationResponse;
import vn.homecare.notification.dto.response.UnreadCountResponse;
import vn.homecare.notification.dto.response.WebPushKeyResponse;
import vn.homecare.notification.service.NotificationService;
import vn.homecare.notification.service.WebPushKeyService;

/** Notification center (API-SV12-001, 002, 012, 014, 017 – US-11-001). Every logged-in role, own data only. */
@RestController
@RequestMapping("/api/v1/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;
    private final WebPushKeyService webPushKeyService;

    public NotificationController(NotificationService notificationService, WebPushKeyService webPushKeyService) {
        this.notificationService = notificationService;
        this.webPushKeyService = webPushKeyService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public Page<NotificationResponse> searchNotifications(
            @AuthenticationPrincipal Jwt jwt, @ParameterObject @Valid NotificationSearchRequest request) {
        return notificationService.search(jwt, request);
    }

    @GetMapping("/unread-count")
    @PreAuthorize("isAuthenticated()")
    public UnreadCountResponse getUnreadCount(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.unreadCount(jwt);
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        notificationService.markRead(jwt, id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void markAllRead(@AuthenticationPrincipal Jwt jwt) {
        notificationService.markAllRead(jwt);
    }

    @GetMapping("/web-push-key")
    @PreAuthorize("isAuthenticated()")
    public WebPushKeyResponse getWebPushKey() {
        return webPushKeyService.publicKey();
    }
}
