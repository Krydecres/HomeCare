package vn.homecare.customer.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Customer favorite or blocked caregiver preference response (API-SV05-014, US-02-009). */
public record CaregiverPreferenceResponse(
        UUID id, UUID caregiverId, UUID careRecipientId, String preference, String reason, Instant updatedAt) {}
