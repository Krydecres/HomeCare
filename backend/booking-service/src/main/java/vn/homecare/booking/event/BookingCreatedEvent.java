package vn.homecare.booking.event;

import java.time.Instant;
import java.util.UUID;

/** Payload for {@code booking.created} (09_Service_Catalog SV08, OQ-045). */
public record BookingCreatedEvent(
        UUID bookingId,
        String bookingCode,
        UUID customerAccountId,
        UUID careRecipientId,
        UUID careServiceId,
        String bookingType,
        String wardCode,
        Instant startTime,
        int shiftCount,
        long totalVnd,
        int policyVersion,
        String channel,
        Instant paymentExpiresAt) {}
