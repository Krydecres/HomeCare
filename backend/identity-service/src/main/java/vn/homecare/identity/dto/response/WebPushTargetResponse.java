package vn.homecare.identity.dto.response;

import java.util.UUID;

/** API-SV04-027: one browser subscription with its keys (decrypted) for Web Push delivery. Internal only. */
public record WebPushTargetResponse(UUID id, String endpoint, String p256dh, String auth) {}
