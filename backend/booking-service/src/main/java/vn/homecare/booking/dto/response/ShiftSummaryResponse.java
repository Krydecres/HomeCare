package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Summary of a care shift (API-SV08-009, US-05-007, US-07-002). */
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
