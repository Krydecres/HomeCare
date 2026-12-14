package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;
import vn.homecare.carerecord.entity.AlertLevel;

/** API-SV10-009: Chỉ số sinh tồn. */
public record VitalSignsResponse(
        UUID id,
        UUID visitId,
        UUID careRecipientId,
        String vitalType,
        String value,
        String unit,
        Instant measuredAt,
        AlertLevel alertLevel) {}
