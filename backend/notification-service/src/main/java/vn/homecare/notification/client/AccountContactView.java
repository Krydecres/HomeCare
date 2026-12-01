package vn.homecare.notification.client;

import java.util.UUID;

/** Response of API-SV04-026 (identity-service AccountContactResponse). Never logged in clear (R-17). */
public record AccountContactView(UUID accountId, String displayName, String email, String phone, String language) {}
