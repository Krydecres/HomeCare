package vn.homecare.booking.client;

import java.util.List;
import java.util.UUID;

/** Response payload from catalog-service API-SV07-017 ({@code POST /internal/v1/pricing/quotes}). */
public record PriceQuoteView(
        UUID careServiceId,
        String priceUnit,
        int quantity,
        int staffCount,
        long unitPriceVnd,
        long baseAmountVnd,
        long surchargeAmountVnd,
        List<AppliedSurchargeView> appliedSurcharges,
        long discountAmountVnd,
        long platformFeeVnd,
        long totalAmountVnd,
        int policyVersion) {

    public record AppliedSurchargeView(String surchargeType, int rateBps, long amountVnd) {}
}
