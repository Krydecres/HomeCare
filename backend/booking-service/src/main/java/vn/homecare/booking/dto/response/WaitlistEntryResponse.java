package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Waitlist entry response including alternative time slot suggestions (API-SV08-014, US-05-006). */
public record WaitlistEntryResponse(
        UUID id,
        UUID customerId,
        UUID careRecipientId,
        UUID careServiceId,
        Instant desiredFrom,
        Instant desiredTo,
        String preferredWardCode,
        String status,
        List<PlannedShiftResponse> suggestedWindows,
        List<String> relaxCriteriaSuggestions,
        Instant createdAt) {}
