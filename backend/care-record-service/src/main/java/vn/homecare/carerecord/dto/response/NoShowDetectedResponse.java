package vn.homecare.carerecord.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV10-013: Sự kiện no-show phát hiện được. */
public record NoShowDetectedResponse(UUID visitId, UUID shiftId, UUID careRecipientId, Instant detectedAt) {

    public NoShowDetectedResponse(UUID visitId, UUID shiftId, UUID careRecipientId) {
        this(visitId, shiftId, careRecipientId, Instant.now());
    }
}
