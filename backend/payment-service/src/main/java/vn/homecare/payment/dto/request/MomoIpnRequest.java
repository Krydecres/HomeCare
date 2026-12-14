package vn.homecare.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** MoMo IPN webhook payload with HMAC-SHA256 signature (API-SV11-003, R-35). */
public record MomoIpnRequest(
        @NotBlank String partnerCode,
        @NotBlank String orderId,
        @NotBlank String requestId,
        @NotNull Long amount,
        String orderInfo,
        String orderType,
        String transId,
        @NotNull Integer resultCode,
        String message,
        String payType,
        Long responseTime,
        String extraData,
        @NotBlank String signature) {}
