package vn.homecare.catalog.dto.response;

/** Promotion validation result (API-SV07-016, US-04-007). */
public record PromotionValidationResponse(
        String code,
        boolean valid,
        long discountAmountVnd,
        long finalAmountVnd,
        boolean platformBorne,
        String message) {}
