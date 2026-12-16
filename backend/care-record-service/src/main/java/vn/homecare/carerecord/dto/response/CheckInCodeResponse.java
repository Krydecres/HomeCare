package vn.homecare.carerecord.dto.response;

import java.time.Instant;

/** API-SV10-007: Mã check-in 6 số. */
public record CheckInCodeResponse(String code, Instant expiresAt) {}
