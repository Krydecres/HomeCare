package vn.homecare.notification.client;

import java.util.UUID;

/** One browser subscription (API-SV04-027): push endpoint + client keys (base64url), from identity-service. */
public record WebPushTarget(UUID id, String endpoint, String p256dh, String auth) {}
