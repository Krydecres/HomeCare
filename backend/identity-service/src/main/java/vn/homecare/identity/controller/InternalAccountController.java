package vn.homecare.identity.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.identity.dto.response.AccountContactResponse;
import vn.homecare.identity.dto.response.WebPushTargetResponse;
import vn.homecare.identity.service.NotificationContactService;

/**
 * API-SV04-026 → 028 – internal, never routed by the gateway: contact data and browser subscriptions needed to deliver
 * notifications (US-11-001, US-11-002). Only the service account of notification-service may call it.
 */
@RestController
@RequestMapping("/internal/v1")
@PreAuthorize(InternalAccountController.NOTIFICATION_SERVICE_ONLY)
public class InternalAccountController {

    static final String NOTIFICATION_SERVICE_ONLY =
            "hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'notification-service'";

    private final NotificationContactService notificationContactService;

    public InternalAccountController(NotificationContactService notificationContactService) {
        this.notificationContactService = notificationContactService;
    }

    @GetMapping("/accounts/{id}/contact")
    @PreAuthorize(NOTIFICATION_SERVICE_ONLY)
    public AccountContactResponse getContact(@PathVariable UUID id) {
        return notificationContactService.contact(id);
    }

    @GetMapping("/accounts/{id}/web-push-subscriptions")
    @PreAuthorize(NOTIFICATION_SERVICE_ONLY)
    public List<WebPushTargetResponse> getWebPushSubscriptions(@PathVariable UUID id) {
        return notificationContactService.webPushTargets(id);
    }

    @DeleteMapping("/web-push-subscriptions/{subscriptionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(NOTIFICATION_SERVICE_ONLY)
    public void removeWebPushSubscription(@PathVariable UUID subscriptionId) {
        notificationContactService.removeExpiredSubscription(subscriptionId);
    }
}
