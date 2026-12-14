package vn.homecare.catalog.dto.response;

import java.util.List;
import java.util.UUID;

/** Detailed price quote response for booking-service (API-SV07-017, US-05-002, US-04-003). */
public record PriceQuoteResponse(
        UUID careServiceId,
        String priceUnit,
        int quantity,
        int staffCount,
        long unitPriceVnd,
        long baseAmountVnd,
        long surchargeAmountVnd,
        List<AppliedSurchargeLine> appliedSurcharges,
        long discountAmountVnd,
        long platformFeeVnd,
        long totalAmountVnd,
        int policyVersion) {

    public record AppliedSurchargeLine(String surchargeType, int rateBps, long amountVnd) {}
}
