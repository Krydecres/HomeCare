package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Manual refund created by accountant; > 2,000,000 VND requires second approver (API-SV11-016, US-10-009). */
public record CreateManualRefundRequest(
        @NotNull UUID paymentId,
        @Positive long amountVnd,
        @NotBlank @Size(max = 500) String reason) {}
