package vn.homecare.payment.dto.response;

/** MoMo IPN acknowledgement (API-SV11-003). */
public record MomoIpnResponse(int resultCode, String message) {

    public static MomoIpnResponse ok(String message) {
        return new MomoIpnResponse(0, message);
    }

    public static MomoIpnResponse fail(int resultCode, String message) {
        return new MomoIpnResponse(resultCode, message);
    }
}
