package vn.homecare.catalog.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Versioned cancellation/commission policy and operational parameters (API-SV07-013, 014, 018). */
public record PolicyVersionResponse(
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
