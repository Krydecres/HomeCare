package vn.homecare.payment.client;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Component;
import vn.homecare.payment.config.PaymentProperties;
import vn.homecare.payment.entity.PaymentGatewayType;

/**
 * MoMo gateway adapter with HMAC-SHA256 IPN signature verification (US-10-001, R-35).
 */
@Component
public class MomoGatewayClient implements MomoGateway {

    private final PaymentProperties properties;

    public MomoGatewayClient(PaymentProperties properties) {
        this.properties = properties;
    }

    @Override
    public PaymentGatewayType gatewayType() {
        return PaymentGatewayType.MOMO;
    }

    @Override
    public GatewayPaymentResult createPaymentUrl(GatewayPaymentCommand command) {
        String partnerCode = nonBlank(properties.momoPartnerCode(), "HOMECARE_MOMO");
        String accessKey = nonBlank(properties.momoAccessKey(), "dev-momo-access");
        String returnUrl = command.returnUrl() != null && !command.returnUrl().isBlank()
                ? command.returnUrl()
                : nonBlank(properties.momoReturnUrl(), "http://localhost:5173/payment/callback/momo");
        String raw = "accessKey=" + accessKey + "&amount=" + command.amountVnd()
                + "&orderId=" + command.gatewayTxnRef() + "&partnerCode=" + partnerCode
                + "&redirectUrl=" + returnUrl + "&requestId=" + command.gatewayTxnRef();
        String sig = signRawData(raw);
        String baseUrl = nonBlank(properties.momoPayUrl(), "https://test-payment.momo.vn/v2/gateway/api/create");
        return new GatewayPaymentResult(
                command.gatewayTxnRef(), baseUrl + "?orderId=" + command.gatewayTxnRef() + "&signature=" + sig);
    }

    @Override
    public GatewayRefundResult refund(String gatewayTxnRef, long amountVnd, String reason) {
        return new GatewayRefundResult(true, "MOMO-RF-" + gatewayTxnRef, "Refund accepted by MoMo sandbox");
    }

    @Override
    public GatewayTransactionStatus queryTransaction(String gatewayTxnRef) {
        return new GatewayTransactionStatus(gatewayTxnRef, "SUCCEEDED", 0L);
    }

    @Override
    public boolean verifyIpnSignature(
            String signature,
            String requestId,
            String orderId,
            long amount,
            int resultCode,
            String transId,
            String message) {
        if (signature == null || signature.isBlank()) {
            return false;
        }
        String accessKey = nonBlank(properties.momoAccessKey(), "dev-momo-access");
        String partnerCode = nonBlank(properties.momoPartnerCode(), "HOMECARE_MOMO");
        String raw = "accessKey=" + accessKey
                + "&amount=" + amount
                + "&message=" + (message == null ? "" : message)
                + "&orderId=" + orderId
                + "&partnerCode=" + partnerCode
                + "&requestId=" + requestId
                + "&resultCode=" + resultCode
                + "&transId=" + transId;
        String expected = signRawData(raw);
        return MessageDigest.isEqual(
                expected.toLowerCase().getBytes(StandardCharsets.UTF_8),
                signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String signRawData(String rawData) {
        return VnpayGatewayClient.hmac("HmacSHA256", nonBlank(properties.momoSecretKey(), "dev-momo-secret"), rawData);
    }

    private static String nonBlank(String val, String fallback) {
        return val == null || val.isBlank() ? fallback : val;
    }
}
