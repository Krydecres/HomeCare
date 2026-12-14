package vn.homecare.catalog.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Create or update a long-term service package (API-SV07-008, US-04-005). */
public record UpsertServicePackageRequest(
        UUID id,
        @NotBlank @Size(max = 30) String code,
        @NotBlank @Size(max = 150) String name,
        @NotNull UUID careServiceId,
        @Min(2) @Max(365) int sessionCount,
        @Min(1) @Max(24) int hoursPerSession,
        @Min(1) @Max(365) int validityDays,
        @Min(0) @Max(5000) int discountBps,
        @NotBlank @Pattern(regexp = "PREPAID|WEEKLY") String paymentCycle,
        @Size(max = 1000) String refundPolicyNote,
        boolean visible) {}
