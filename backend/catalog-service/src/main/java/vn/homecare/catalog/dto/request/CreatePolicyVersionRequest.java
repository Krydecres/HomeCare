package vn.homecare.catalog.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Map;

/** Create a new immutable policy version and operational parameters (API-SV07-014, US-04-006, US-13-006). */
public record CreatePolicyVersionRequest(
        @NotEmpty Map<String, Integer> cancelRules,
        @NotEmpty Map<String, Integer> commissionBpsByLevel,
        @Min(0) @Max(5000) int defaultHospitalShareBps,
        @Min(0) long platformFeeVnd,
        @Min(0) long noShowFeeVnd,
        @Min(0) @Max(168) int payoutHoldHours,
        Map<String, Integer> operationalParams,
        @NotNull Instant effectiveFrom,
        @Size(max = 1000) String changeNote) {}
