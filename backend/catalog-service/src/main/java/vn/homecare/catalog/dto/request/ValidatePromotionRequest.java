package vn.homecare.catalog.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/** Validate a promotion code during booking quote (API-SV07-016, US-04-007). */
public record ValidatePromotionRequest(
        @NotBlank String code, @Min(1000) long orderAmountVnd) {}
