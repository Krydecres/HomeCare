package vn.homecare.payment.client;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Active policy contract aligned with catalog-service PolicyVersionResponse (API-SV07-018). */
public record PolicyVersionView(
        UUID id,
        int policyVersion,
        Map<String, Integer> cancelRules,
        Map<String, Integer> commissionPctBps,
        int urgentSurchargePctBps,
        long platformFeeVnd,
        long minCalloutFeeVnd,
        int freeRescheduleBeforeHours,
        Map<String, Integer> caregiverCancelPenalties,
        Instant effectiveFrom,
        String status,
        String createdBy,
        String note,
        Instant createdAt) {}
