package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV10-012: Ghi chú ca. */
public record CareNoteResponse(UUID id, UUID visitId, String content, boolean isHandover, Instant createdAt) {}
