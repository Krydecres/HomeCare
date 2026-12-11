package vn.homecare.payment.client;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import vn.homecare.payment.config.PaymentProperties;
import vn.homecare.payment.entity.PaymentGatewayType;

/**
 * VNPay gateway adapter with standard HMAC-SHA512 request signing and constant-time IPN verification (US-10-001).
 */
@Component
public class VnpayGatewayClient implements VnpayGateway {

    private static final DateTimeFormatter VNP_TIME =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final PaymentProperties properties;

    public VnpayGatewayClient(PaymentProperties properties) {
        this.properties = properties;
    }

    @Override
    public PaymentGatewayType gatewayType() {
        return PaymentGatewayType.VNPAY;
    }

    @Override
    public GatewayPaymentResult createPaymentUrl(GatewayPaymentCommand command) {
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", nonBlank(properties.vnpayTmnCode(), "HOMECARE_DEV"));
        params.put("vnp_Amount", String.valueOf(command.amountVnd() * 100L));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", command.gatewayTxnRef());
        params.put("vnp_OrderInfo", command.orderInfo());
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put(
                "vnp_ReturnUrl",
                command.returnUrl() != null && !command.returnUrl().isBlank()
                        ? command.returnUrl()
                        : nonBlank(properties.vnpayReturnUrl(), "http://localhost:5173/payment/callback/vnpay"));
        params.put("vnp_IpAddr", command.clientIp() != null ? command.clientIp() : "127.0.0.1");
        params.put("vnp_CreateDate", VNP_TIME.format(Instant.now()));

        String secureHash = signParams(params);
        String query = buildQuery(params) + "&vnp_SecureHash=" + urlEncode(secureHash);
        String baseUrl = nonBlank(properties.vnpayPayUrl(), "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        return new GatewayPaymentResult(command.gatewayTxnRef(), baseUrl + "?" + query);
    }

    @Override
    public GatewayRefundResult refund(String gatewayTxnRef, long amountVnd, String reason) {
        return new GatewayRefundResult(true, "VNP-RF-" + gatewayTxnRef, "Refund accepted by VNPay sandbox");
    }

    @Override
    public GatewayTransactionStatus queryTransaction(String gatewayTxnRef) {
        return new GatewayTransactionStatus(gatewayTxnRef, "SUCCEEDED", 0L);
    }

    @Override
    public boolean verifyIpnSignature(Map<String, String> vnpParams) {
        if (vnpParams == null || vnpParams.isEmpty()) {
            return false;
        }
        String receivedHash = vnpParams.get("vnp_SecureHash");
        if (receivedHash == null || receivedHash.isBlank()) {
            return false;
        }
        Map<String, String> filtered = new TreeMap<>();
        for (Map.Entry<String, String> entry : vnpParams.entrySet()) {
            String key = entry.getKey();
            String val = entry.getValue();
            if (key != null
                    && !key.equals("vnp_SecureHash")
                    && !key.equals("vnp_SecureHashType")
                    && val != null
                    && !val.isEmpty()) {
                filtered.put(key, val);
            }
        }
        String expected = signParams(filtered);
        return MessageDigest.isEqual(
                expected.toLowerCase().getBytes(StandardCharsets.UTF_8),
                receivedHash.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String signParams(Map<String, String> vnpParams) {
        Map<String, String> sorted = new TreeMap<>(vnpParams);
        String hashData = buildQuery(sorted);
        return hmac("HmacSHA512", nonBlank(properties.vnpayHashSecret(), "dev-vnpay-hmac-secret"), hashData);
    }

    private static String buildQuery(Map<String, String> sorted) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sorted.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append('&');
            }
            sb.append(urlEncode(entry.getKey())).append('=').append(urlEncode(entry.getValue()));
        }
        return sb.toString();
    }

    private static String urlEncode(String val) {
        return URLEncoder.encode(val, StandardCharsets.US_ASCII);
    }

    static String hmac(String algo, String secret, String data) {
        try {
            Mac mac = Mac.getInstance(algo);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), algo));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Cannot compute HMAC signature", e);
        }
    }

    private static String nonBlank(String val, String fallback) {
        return val == null || val.isBlank() ? fallback : val;
    }
}
