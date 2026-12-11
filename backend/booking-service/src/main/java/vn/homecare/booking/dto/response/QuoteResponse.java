package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Detailed 15-minute quote response (API-SV08-001, US-05-002). */
public record QuoteResponse(
        UUID quoteId,
        UUID careRecipientId,
        UUID careServiceId,
        String bookingType,
        Instant startAt,
        Instant endAt,
        String wardCode,
        long unitPriceVnd,
        long baseAmountVnd,
        long surchargeAmountVnd,
        List<QuoteLineItemResponse> lines,
        long discountAmountVnd,
        long platformFeeVnd,
        long totalVnd,
        int policyVersion,
        Map<String, Integer> cancelRules,
        boolean requiresMedicalOrder,
        Instant expiresAt) {}
