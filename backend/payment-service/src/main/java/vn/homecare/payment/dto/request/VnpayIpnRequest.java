package vn.homecare.payment.dto.request;

import java.util.Map;

/** VNPay IPN query parameter payload (API-SV11-002, R-35). */
public record VnpayIpnRequest(
        String tmnCode,
        long amountVnd,
        String txnRef,
        String responseCode,
        String transactionStatus,
        String bankCode,
        String transactionNo,
        String secureHash,
        Map<String, String> rawParams) {

    public static VnpayIpnRequest fromParams(Map<String, String> params) {
        long rawAmount = Long.parseLong(params.getOrDefault("vnp_Amount", "0"));
        return new VnpayIpnRequest(
                params.get("vnp_TmnCode"),
                rawAmount / 100L,
                params.get("vnp_TxnRef"),
                params.get("vnp_ResponseCode"),
                params.get("vnp_TransactionStatus"),
                params.get("vnp_BankCode"),
                params.get("vnp_TransactionNo"),
                params.get("vnp_SecureHash"),
                params);
    }

    public boolean isGatewaySuccess() {
        return "00".equals(responseCode) && (transactionStatus == null || "00".equals(transactionStatus));
    }
}
