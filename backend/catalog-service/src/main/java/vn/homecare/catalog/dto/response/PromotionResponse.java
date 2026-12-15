package vn.homecare.catalog.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Promotion / compensation voucher response (API-SV07-015, US-04-007). */
public record PromotionResponse(
        UUID id,
        String code,
        String name,
        String discountType,
        long discountValue,
        Long maxDiscountVnd,
        long minOrderVnd,
        int maxUses,
        int usedCount,
        boolean onePerAccount,
        boolean compensationVoucher,
        UUID targetAccountId,
        Instant validFrom,
        Instant validTo,
        boolean active) {}
