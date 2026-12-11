package vn.homecare.payment.client;

import java.util.Map;

/** VNPay payment gateway + HMAC-SHA512 IPN signature contract (NM-0110, US-10-001). */
public interface VnpayGateway extends PaymentGateway {

    boolean verifyIpnSignature(Map<String, String> vnpParams);

    String signParams(Map<String, String> vnpParams);
}
