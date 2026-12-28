package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Internal shift snapshot for care-record-service, dispatch-service, and payment-service (API-SV08-016). */
public record InternalShiftResponse(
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
        long incentiveVnd,
        int policyVersion,
        String wardCode,
        String locationSnapshot) {
    public InternalShiftResponse(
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
        this(
                id,
                bookingId,
                bookingCode,
                shiftCode,
                customerId,
                careRecipientId,
                careServiceId,
                startAt,
                endAt,
                status,
                caregiverId,
                caregiverAccountId,
                backupCaregiverId,
                backupCaregiverAccountId,
                priceVnd,
                0L,
                policyVersion,
                wardCode,
                locationSnapshot);
    }
}
