package vn.homecare.booking.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Payload for {@code booking.confirmed} emitted when payment succeeds (09_Service_Catalog SV08, OQ-045). */
public record BookingConfirmedEvent(
        UUID bookingId,
        String bookingCode,
        UUID customerAccountId,
        UUID careRecipientId,
        UUID careServiceId,
        String bookingType,
        String wardCode,
        Instant startTime,
        int shiftCount,
        UUID selectedCaregiverId,
        boolean acceptBackupCaregiver,
        List<ConfirmedShiftPayload> shifts) {

    public record ConfirmedShiftPayload(
            UUID shiftId, String shiftCode, Instant startAt, Instant endAt, long priceVnd) {}
}
