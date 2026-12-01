package vn.homecare.notification.client;

import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * Internal identity-service APIs used to deliver notifications (API-SV04-026 → 028, service account of
 * notification-service). Called through Eureka, wrapped by Resilience4j in the service layer.
 */
@HttpExchange("/internal/v1")
public interface IdentityAccountClient {

    /** API-SV04-026: e-mail / phone / name of an account, for e-mail and SMS fallback. */
    @GetExchange("/accounts/{id}/contact")
    AccountContactView contact(@PathVariable UUID id);

    /** API-SV04-027: browser subscriptions (decrypted) of an account. */
    @GetExchange("/accounts/{id}/web-push-subscriptions")
    List<WebPushTarget> webPushSubscriptions(@PathVariable UUID id);

    /** API-SV04-028: the push service answered 404/410 – the subscription is gone. */
    @DeleteExchange("/web-push-subscriptions/{subscriptionId}")
    void removeWebPushSubscription(@PathVariable UUID subscriptionId);
}
