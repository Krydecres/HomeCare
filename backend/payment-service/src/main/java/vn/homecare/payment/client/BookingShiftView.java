package vn.homecare.payment.client;

import java.time.Instant;
import java.util.UUID;

/** Internal shift snapshot aligned with booking-service InternalShiftResponse (API-SV08-016). */
public record BookingShiftView(
        UUID id,
        UUID bookingId,
        String bookingCode,
        String shiftCode,
        UUID customerId,
        UUID careRecipientId,
        UUID careServiceId,
        Instant startAt,
        Instant endAt,
        String status,
        UUID caregiverId,
        UUID caregiverAccountId,
        UUID backupCaregiverId,
        UUID backupCaregiverAccountId,
        long priceVnd,
        int policyVersion,
        String wardCode,
        String locationSnapshot) {

    public UUID effectiveCaregiverAccountId() {
        return caregiverAccountId != null ? caregiverAccountId : caregiverId;
    }
}
