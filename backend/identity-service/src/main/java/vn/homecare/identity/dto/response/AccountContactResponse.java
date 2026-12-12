package vn.homecare.identity.dto.response;

import java.util.UUID;

/**
 * API-SV04-026: where to reach an account (internal, notification-service only). Phone/email in clear because the
 * caller must deliver to them; never logged, never routed to the browser.
 */
public record AccountContactResponse(UUID accountId, String displayName, String email, String phone, String language) {}
