package vn.homecare.payment.client;

/** MoMo payment gateway + HMAC-SHA256 IPN signature contract (NM-0278, US-10-001). */
public interface MomoGateway extends PaymentGateway {

    boolean verifyIpnSignature(
            String signature,
            String requestId,
            String orderId,
            long amount,
            int resultCode,
            String transId,
            String message);

    String signRawData(String rawData);
}
