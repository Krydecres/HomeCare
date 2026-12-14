package vn.homecare.payment.client;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Internal booking snapshot aligned with booking-service InternalBookingResponse (API-SV08-015). */
public record BookingAmountView(
        UUID id,
        String bookingCode,
        UUID customerId,
        UUID careRecipientId,
        UUID careServiceId,
        String bookingType,
        String status,
        int policyVersion,
        long totalVnd,
        String wardCode,
        Instant paymentExpiresAt,
        List<BookingShiftSummary> shifts) {

    public record BookingShiftSummary(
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
}
