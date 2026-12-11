package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Created/updated booking response (API-SV08-002). */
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
        List<ShiftSummaryResponse> shifts) {}
