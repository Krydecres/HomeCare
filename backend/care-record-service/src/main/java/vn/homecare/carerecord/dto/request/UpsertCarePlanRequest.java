package vn.homecare.carerecord.dto.request;

import jakarta.validation.constraints.NotNull;

/** API-SV10-002: Tạo / sửa care plan. */
public record UpsertCarePlanRequest(
        @NotNull Integer planVersion, @NotNull String status, java.time.Instant approvedByCustomerAt) {}
