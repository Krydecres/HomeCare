package vn.homecare.notification.dto.response;

/** API-SV12-012: VAPID public key (base64url) for PushManager.subscribe(applicationServerKey). */
public record WebPushKeyResponse(String publicKey) {}
