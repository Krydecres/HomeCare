package vn.homecare.payment.dto.response;

import java.util.UUID;

/** Payment initiation response returning gateway redirect URL (API-SV11-001, API-SV11-004, API-SV11-007). */
public record PaymentRedirectResponse(
        UUID paymentId, String gateway, String gatewayTxnRef, long amountVnd, String purpose, String paymentUrl) {}
