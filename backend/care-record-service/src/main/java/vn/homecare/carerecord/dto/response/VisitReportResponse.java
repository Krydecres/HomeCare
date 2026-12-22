package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV10-013: Báo cáo cuối ca. */
public record VisitReportResponse(UUID id, UUID visitId, String summary, Instant sentAt, Instant createdAt) {}
