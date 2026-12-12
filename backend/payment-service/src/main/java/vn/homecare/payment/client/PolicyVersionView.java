package vn.homecare.payment.client;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Active policy contract aligned with catalog-service PolicyVersionResponse (API-SV07-018). */
public record PolicyVersionView(
        UUID id,
        int policyVersion,
        Map<String, Integer> cancelRules,
        Map<String, Integer> commissionBpsByLevel,
        int defaultHospitalShareBps,
        long platformFeeVnd,
        long noShowFeeVnd,
        int payoutHoldHours,
        Map<String, Integer> operationalParams,
        Instant effectiveFrom,
        String status,
        String createdBy,
        String changeNote,
        Instant createdAt) {}
