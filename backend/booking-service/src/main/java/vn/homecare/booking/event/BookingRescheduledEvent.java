package vn.homecare.booking.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for {@code booking.rescheduled} (09_Service_Catalog SV08, US-05-009, OQ-045). */
public record BookingRescheduledEvent(
        UUID bookingId,
        UUID shiftId,
        UUID customerAccountId,
        UUID caregiverAccountId,
        String wardCode,
        UUID careServiceId,
        Instant previousStartAt,
        Instant previousEndAt,
        Instant newStartAt,
        Instant newEndAt,
        long priceDeltaVnd,
        boolean keepSameCaregiver,
        String reason) {}
