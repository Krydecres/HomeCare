package vn.homecare.booking.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for {@code shift.extended} (09_Service_Catalog SV08, US-05-010, US-10-009). */
public record ShiftExtendedEvent(
        UUID bookingId,
        UUID shiftId,
        UUID customerAccountId,
        UUID caregiverAccountId,
        int additionalMinutes,
        int totalExtendedMinutes,
        long additionalPriceVnd,
        Instant newEndAt) {}
