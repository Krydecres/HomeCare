package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Suggested alternative time window when no caregiver is available at the requested slot (API-SV08-021, WF-C-16). */
public record AlternativeSlotResponse(UUID id, Instant startAt, Instant endAt, int availableCount) {}
