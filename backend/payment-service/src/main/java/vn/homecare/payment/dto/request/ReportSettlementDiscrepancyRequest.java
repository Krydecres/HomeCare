package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Partner hospital report of shift share discrepancy (API-SV11-026, US-10-015). */
public record ReportSettlementDiscrepancyRequest(
        @NotNull UUID shiftId,
        @PositiveOrZero long expectedShareVnd,
        @NotBlank @Size(max = 500) String note) {}
