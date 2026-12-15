package vn.homecare.catalog.dto.response;

import java.time.LocalDate;
import java.util.UUID;

/** Service price row response (API-SV07-005, US-04-003). */
public record ServicePriceResponse(
        UUID id,
        UUID careServiceId,
        String priceUnit,
        String caregiverLevel,
        String wardCode,
        long priceVnd,
        LocalDate effectiveFrom,
        LocalDate effectiveTo) {}
