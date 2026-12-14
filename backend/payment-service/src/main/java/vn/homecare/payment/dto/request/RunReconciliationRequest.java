package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.List;

/** Trigger gateway transaction reconciliation against internal payments (API-SV11-018, US-10-008). */
public record RunReconciliationRequest(
        @NotNull LocalDate runDate,
        @NotBlank @Pattern(regexp = "VNPAY|MOMO") String source,
        List<GatewaySettlementItem> gatewayItems) {

    public record GatewaySettlementItem(String gatewayTxnRef, long amountVnd, String gatewayStatus) {}
}
