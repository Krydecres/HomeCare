package vn.homecare.notification.service;

import vn.homecare.notification.client.WebPushSender.VapidKeys;
import vn.homecare.notification.dto.response.WebPushKeyResponse;

/** VAPID keys of the Web Push sender: from env, else generated once and stored encrypted (US-11-001). */
public interface WebPushKeyService {

    VapidKeys keys();

    WebPushKeyResponse publicKey();
}
