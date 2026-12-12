package vn.homecare.notification.dto.response;

import java.time.Instant;

/** API-SV12-016 (US-11-006): the minimum an emergency contact needs – what happened and whom to call. */
public record EmergencyLinkResponse(String reason, String message, String hotline, Instant expiresAt) {}
