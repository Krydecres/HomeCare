package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Full booking detail with shifts and status timeline (API-SV08-004, US-05-007). */
public record BookingDetailResponse(
        UUID id,
        String bookingCode,
        UUID customerId,
        UUID careRecipientId,
        UUID careServiceId,
        String bookingType,
        String status,
        int policyVersion,
        List<QuoteLineItemResponse> lines,
        long totalVnd,
        String promotionCode,
        String wardCode,
        String locationSnapshot,
        String notes,
        String channel,
        UUID selectedCaregiverId,
        boolean requiresMedicalOrder,
        Instant paymentExpiresAt,
        Instant createdAt,
        List<ShiftSummaryResponse> shifts,
        List<BookingTimelineItemResponse> timeline) {}
