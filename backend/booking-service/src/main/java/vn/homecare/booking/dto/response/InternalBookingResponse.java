package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Internal booking snapshot for payment-service and other services (API-SV08-015). */
public record InternalBookingResponse(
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
        List<ShiftSummaryResponse> shifts) {}
