package vn.homecare.payment.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/** VNPay standard IPN acknowledgement (API-SV11-002). */
public record VnpayIpnResponse(
        @JsonProperty("RspCode") String rspCode,
        @JsonProperty("Message") String message) {

    public static VnpayIpnResponse ok(String msg) {
        return new VnpayIpnResponse("00", msg);
    }

    public static VnpayIpnResponse fail(String code, String msg) {
        return new VnpayIpnResponse(code, msg);
    }
}
