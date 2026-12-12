package vn.homecare.identity.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.identity.dto.response.AccountContactResponse;
import vn.homecare.identity.dto.response.WebPushTargetResponse;

/** Data notification-service needs to deliver to an account (API-SV04-026 → 028). */
public interface NotificationContactService {

    AccountContactResponse contact(UUID accountId);

    List<WebPushTargetResponse> webPushTargets(UUID accountId);

    /** The push service answered 404/410: the browser unsubscribed. */
    void removeExpiredSubscription(UUID subscriptionId);
}
