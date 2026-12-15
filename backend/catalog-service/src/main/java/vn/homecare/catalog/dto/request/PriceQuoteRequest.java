package vn.homecare.catalog.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.UUID;

/** Internal price + surcharge quote calculation request (API-SV07-017, US-05-002, US-04-003). */
public record PriceQuoteRequest(
        @NotNull UUID careServiceId,

        @NotBlank @Pattern(regexp = "HOUR|SHIFT_12H|SHIFT_24H|DAY")
        String priceUnit,

        @Min(1) @Max(365) int quantity,
        String caregiverLevel,
        @NotBlank String wardCode,
        @NotNull Instant startTime,
        @Min(1) @Max(2) int staffCount,
        String promotionCode,
        UUID accountId) {}
