package vn.homecare.booking.client;

import java.time.Instant;
import java.util.UUID;

/** Request payload for catalog-service API-SV07-017 ({@code POST /internal/v1/pricing/quotes}). */
public record PriceQuoteQuery(
        UUID careServiceId,
        String priceUnit,
        int quantity,
        String caregiverLevel,
        String wardCode,
        Instant startTime,
        int staffCount,
        String promotionCode,
        UUID accountId) {}
