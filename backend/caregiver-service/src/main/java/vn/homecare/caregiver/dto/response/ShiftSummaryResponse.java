package vn.homecare.caregiver.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Local DTO matching booking-service API-SV08-009. */
public record ShiftSummaryResponse(
        UUID id,
        UUID bookingId,
        String shiftCode,
        UUID careRecipientId,
        UUID careServiceId,
        Instant startAt,
        Instant endAt,
        String status,
        UUID caregiverId,
        UUID backupCaregiverId,
        long priceVnd,
        String wardCode,
        Instant holdExpiresAt) {}
