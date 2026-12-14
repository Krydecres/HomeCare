package vn.homecare.catalog.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Create or update a promotion / compensation voucher (API-SV07-015, US-04-007). */
public record UpsertPromotionRequest(
        UUID id,
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Pattern(regexp = "PERCENT|AMOUNT") String discountType,
        @Min(1) long discountValue,
        Long maxDiscountVnd,
        @Min(0) long minOrderVnd,
        @Min(1) int maxUses,
        boolean onePerAccount,
        boolean compensationVoucher,
        UUID targetAccountId,
        @NotNull Instant validFrom,
        @NotNull Instant validTo,
        boolean active) {}
