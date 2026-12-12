package vn.homecare.booking.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Detailed 15-minute quote response (API-SV08-001, US-05-002, US-05-003, US-05-004, US-05-005, US-05-016). */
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
        Instant expiresAt,
        List<PlannedShiftResponse> plannedShifts,
        int shiftCount,
        String safetyNotice) {

    public QuoteResponse(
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
            Instant expiresAt) {
        this(
                quoteId,
                careRecipientId,
                careServiceId,
                bookingType,
                startAt,
                endAt,
                wardCode,
                unitPriceVnd,
                baseAmountVnd,
                surchargeAmountVnd,
                lines,
                discountAmountVnd,
                platformFeeVnd,
                totalVnd,
                policyVersion,
                cancelRules,
                requiresMedicalOrder,
                expiresAt,
                List.of(new PlannedShiftResponse(startAt, endAt)),
                1,
                null);
    }
}
