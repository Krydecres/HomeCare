package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Created/updated booking response (API-SV08-002, API-SV08-006). */
public record BookingResponse(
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
        String channel,
        UUID selectedCaregiverId,
        boolean requiresMedicalOrder,
        Instant paymentExpiresAt,
        Instant createdAt,
        List<ShiftSummaryResponse> shifts,
        boolean nightRestAvailable,
        String rrule,
        LocalDate untilDate,
        String safetyNotice) {

    public BookingResponse(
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
            String channel,
            UUID selectedCaregiverId,
            boolean requiresMedicalOrder,
            Instant paymentExpiresAt,
            Instant createdAt,
            List<ShiftSummaryResponse> shifts) {
        this(
                id,
                bookingCode,
                customerId,
                careRecipientId,
                careServiceId,
                bookingType,
                status,
                policyVersion,
                totalVnd,
                wardCode,
                channel,
                selectedCaregiverId,
                requiresMedicalOrder,
                paymentExpiresAt,
                createdAt,
                shifts,
                false,
                null,
                null,
                null);
    }
}
