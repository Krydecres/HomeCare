package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/**
 * Per-shift partner hospital reconciliation line; excludes customer health/address PII (US-10-015, API-SV11-024).
 */
public record PartnerSettlementLineResponse(
        UUID id,
        UUID shiftId,
        String shiftCode,
        UUID caregiverId,
        long grossVnd,
        long partnerShareVnd,
        String status,
        Instant completedAt) {}
