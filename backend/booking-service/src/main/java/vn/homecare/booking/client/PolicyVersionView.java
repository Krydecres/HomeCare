package vn.homecare.booking.client;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Response payload from catalog-service API-SV07-018 ({@code GET /internal/v1/policies/active}). */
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
