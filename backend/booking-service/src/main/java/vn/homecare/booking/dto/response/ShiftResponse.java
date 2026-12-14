package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Updated shift response returned by extension & caregiver-cancellation endpoints (API-SV08-011, API-SV08-012). */
public record ShiftResponse(
        UUID id,
        UUID bookingId,
        String shiftCode,
        Instant startAt,
        Instant endAt,
        String status,
        UUID caregiverId,
        long priceVnd,
        int extendedMinutes,
        int rescheduleCount,
        String cancelledBy,
        String cancelReason) {}
