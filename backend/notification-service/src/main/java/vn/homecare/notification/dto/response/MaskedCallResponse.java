package vn.homecare.notification.dto.response;

import java.time.Instant;

/** API-SV12-006: dial {@code dialNumber} then type {@code extension} (mock provider, US-11-004). */
public record MaskedCallResponse(String dialNumber, String extension, Instant expiresAt) {}
