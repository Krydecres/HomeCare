package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Monthly partner hospital settlement summary (API-SV11-023, API-SV11-025). */
public record PartnerSettlementResponse(
        UUID id,
        UUID partnerOrgId,
        String period,
        int totalShifts,
        long shareVnd,
        String status,
        UUID confirmedBy,
        Instant confirmedAt) {}
