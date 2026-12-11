package vn.homecare.payment.client;

import vn.homecare.payment.entity.PaymentGatewayType;

/** Common abstraction across VNPay and MoMo payment gateways (NM-0109, US-10-001). */
public interface PaymentGateway {

    PaymentGatewayType gatewayType();

    GatewayPaymentResult createPaymentUrl(GatewayPaymentCommand command);

    GatewayRefundResult refund(String gatewayTxnRef, long amountVnd, String reason);

    GatewayTransactionStatus queryTransaction(String gatewayTxnRef);

    record GatewayPaymentCommand(
            String gatewayTxnRef, long amountVnd, String orderInfo, String returnUrl, String clientIp) {}

    record GatewayPaymentResult(String gatewayTxnRef, String paymentUrl) {}

    record GatewayRefundResult(boolean succeeded, String gatewayRefundRef, String message) {}

    record GatewayTransactionStatus(String gatewayTxnRef, String status, long amountVnd) {}
}
