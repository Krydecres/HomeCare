package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV10-017: Báo bạo hành. */
public record AbuseReportResponse(UUID id, UUID visitId, String status, Instant createdAt) {}
