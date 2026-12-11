package vn.homecare.booking.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Payload for {@code booking.cancelled} (09_Service_Catalog SV08, OQ-045). */
public record BookingCancelledEvent(
        UUID bookingId,
        String bookingCode,
        UUID customerAccountId,
        UUID careRecipientId,
        UUID careServiceId,
        String wardCode,
        Instant startTime,
        int shiftCount,
        String reason,
        String cancelledBy,
        long refundVnd,
        long feeVnd,
        int policyVersion,
        List<UUID> shiftIds) {}
