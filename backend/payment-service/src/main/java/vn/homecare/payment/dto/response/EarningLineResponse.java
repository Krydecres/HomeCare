package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Caregiver per-shift breakdown: gross -> commission -> partner share -> tax -> net (API-SV11-009). */
public record EarningLineResponse(
        UUID id,
        UUID bookingId,
        UUID shiftId,
        String shiftCode,
        UUID partnerOrgId,
        String partnerOrgName,
        long grossVnd,
        long commissionVnd,
        long partnerShareVnd,
        long taxVnd,
        long netVnd,
        String status,
        Instant availableAt,
        Instant completedAt) {}
