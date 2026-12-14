package vn.homecare.catalog.dto.response;

import java.util.UUID;

/** Long-term care package response (API-SV07-007, API-SV07-008, US-04-005). */
public record ServicePackageResponse(
        UUID id,
        String code,
        String name,
        UUID careServiceId,
        String careServiceName,
        int sessionCount,
        int hoursPerSession,
        int validityDays,
        int discountBps,
        String paymentCycle,
        String refundPolicyNote,
        boolean visible) {}
