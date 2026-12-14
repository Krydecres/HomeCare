package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Paginated booking list item (API-SV08-003, US-05-007). */
public record BookingSummaryResponse(
        UUID id,
        String bookingCode,
        UUID careRecipientId,
        UUID careServiceId,
        String bookingType,
        String status,
        long totalVnd,
        String wardCode,
        Instant firstShiftStartAt,
        Instant lastShiftEndAt,
        int shiftCount,
        Instant createdAt) {}
