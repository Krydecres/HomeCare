package vn.homecare.review.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Resolve a dispute and emit {@code dispute.resolved} (API-SV13-006, US-12-005). */
public record ResolveDisputeRequest(
        @NotBlank @Pattern(regexp = "REJECTED|PARTIAL_REFUND|FULL_REFUND|WARNING|SUSPEND|REVOKE")
        String decision,

        @Min(0) long refundAmountVnd,
        @NotBlank @Size(max = 2000) String decisionNote) {}
