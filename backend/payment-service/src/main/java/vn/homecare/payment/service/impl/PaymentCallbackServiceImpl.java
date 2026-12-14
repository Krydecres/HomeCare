package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.payment.client.MomoGateway;
import vn.homecare.payment.client.VnpayGateway;
import vn.homecare.payment.config.PaymentProperties;
import vn.homecare.payment.dto.request.MomoIpnRequest;
import vn.homecare.payment.dto.request.VnpayIpnRequest;
import vn.homecare.payment.dto.response.LedgerPosting;
import vn.homecare.payment.dto.response.MomoIpnResponse;
import vn.homecare.payment.dto.response.VnpayIpnResponse;
import vn.homecare.payment.entity.Payment;
import vn.homecare.payment.entity.PaymentPurpose;
import vn.homecare.payment.entity.PaymentStatus;
import vn.homecare.payment.entity.Wallet;
import vn.homecare.payment.entity.WalletOwnerType;
import vn.homecare.payment.event.PaymentFailedEvent;
import vn.homecare.payment.event.PaymentSucceededEvent;
import vn.homecare.payment.repository.PaymentRepository;
import vn.homecare.payment.repository.WalletRepository;
import vn.homecare.payment.service.InvoiceService;
import vn.homecare.payment.service.LedgerService;
import vn.homecare.payment.service.PaymentCallbackService;
import vn.homecare.payment.service.WalletService;

/**
 * Signed, idempotent VNPay & MoMo IPN callback processor (API-SV11-002, API-SV11-003, R-35).
 */
@Service
public class PaymentCallbackServiceImpl implements PaymentCallbackService {

    private final PaymentRepository paymentRepository;
    private final WalletRepository walletRepository;
    private final VnpayGateway vnpayGateway;
    private final MomoGateway momoGateway;
    private final LedgerService ledgerService;
    private final WalletService walletService;
    private final InvoiceService invoiceService;
    private final PaymentProperties properties;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public PaymentCallbackServiceImpl(
            PaymentRepository paymentRepository,
            WalletRepository walletRepository,
            VnpayGateway vnpayGateway,
            MomoGateway momoGateway,
            LedgerService ledgerService,
            WalletService walletService,
            InvoiceService invoiceService,
            PaymentProperties properties,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            JsonMapper jsonMapper,
            Clock clock) {
        this.paymentRepository = paymentRepository;
        this.walletRepository = walletRepository;
        this.vnpayGateway = vnpayGateway;
        this.momoGateway = momoGateway;
        this.ledgerService = ledgerService;
        this.walletService = walletService;
        this.invoiceService = invoiceService;
        this.properties = properties;
        this.outbox = outbox;
        this.audit = audit;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public VnpayIpnResponse handleVnpayIpn(VnpayIpnRequest request, String clientIp) {
        if (!isIpAllowed(clientIp)) {
            return VnpayIpnResponse.fail("97", "INVALID_SIGNATURE");
        }
        if (!vnpayGateway.verifyIpnSignature(request.rawParams())) {
            return VnpayIpnResponse.fail("97", "INVALID_SIGNATURE");
        }
        Payment payment =
                paymentRepository.findByGatewayTxnRef(request.txnRef()).orElse(null);
        if (payment == null) {
            return VnpayIpnResponse.fail("01", "Order not Found");
        }
        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            return VnpayIpnResponse.fail("02", "Order already confirmed");
        }
        if (request.amountVnd() != payment.getAmountVnd()) {
            return VnpayIpnResponse.fail("04", "AMOUNT_MISMATCH");
        }

        String rawJson = jsonMapper.writeValueAsString(request.rawParams());
        if (request.isGatewaySuccess()) {
            completePayment(payment, rawJson);
        } else {
            failPayment(payment, rawJson, "VNPay responseCode=" + request.responseCode());
        }
        return VnpayIpnResponse.ok("Confirm Success");
    }

    @Override
    @Transactional
    public MomoIpnResponse handleMomoIpn(MomoIpnRequest request) {
        boolean sigValid = momoGateway.verifyIpnSignature(
                request.signature(),
                request.requestId(),
                request.orderId(),
                request.amount(),
                request.resultCode(),
                request.transId(),
                request.message());
        if (!sigValid) {
            return MomoIpnResponse.fail(10, "INVALID_SIGNATURE");
        }
        Payment payment =
                paymentRepository.findByGatewayTxnRef(request.orderId()).orElse(null);
        if (payment == null) {
            return MomoIpnResponse.fail(11, "ORDER_NOT_FOUND");
        }
        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            return MomoIpnResponse.ok("Order already confirmed");
        }
        if (request.amount() != payment.getAmountVnd()) {
            return MomoIpnResponse.fail(12, "AMOUNT_MISMATCH");
        }

        String rawJson = jsonMapper.writeValueAsString(request);
        if (request.resultCode() == 0) {
            completePayment(payment, rawJson);
        } else {
            failPayment(payment, rawJson, "MoMo resultCode=" + request.resultCode());
        }
        return MomoIpnResponse.ok("Confirm Success");
    }

    private void completePayment(Payment payment, String rawJson) {
        Instant now = Instant.now(clock);
        payment.markSucceeded(now, rawJson);
        paymentRepository.save(payment);

        if (payment.getPaymentPurpose() == PaymentPurpose.TIP && payment.getTargetCaregiverId() != null) {
            // Tips go 100% directly to caregiver available wallet (US-10-011)
            Wallet wallet = walletService.getOrCreateWallet(WalletOwnerType.CAREGIVER, payment.getTargetCaregiverId());
            wallet.addAvailable(payment.getAmountVnd());
            walletRepository.save(wallet);
            ledgerService.recordJournal(
                    "PAYMENT",
                    payment.getId(),
                    "100% tip credit to caregiver " + payment.getTargetCaregiverId(),
                    List.of(
                            LedgerPosting.debit("CASH_CLEARING", payment.getAmountVnd()),
                            LedgerPosting.credit("CAREGIVER_AVAILABLE", payment.getAmountVnd())));
        } else {
            ledgerService.recordJournal(
                    "PAYMENT",
                    payment.getId(),
                    "Customer escrow capture for booking " + payment.getBookingId(),
                    List.of(
                            LedgerPosting.debit("CASH_CLEARING", payment.getAmountVnd()),
                            LedgerPosting.credit("ESCROW", payment.getAmountVnd())));
        }

        invoiceService.issueForPayment(payment, null, null, null, null);
        outbox.record(
                "Payment",
                payment.getId(),
                "payment.succeeded",
                new PaymentSucceededEvent(
                        payment.getId(),
                        payment.getBookingId(),
                        payment.getCustomerId(),
                        payment.getAmountVnd(),
                        payment.getGateway().name(),
                        payment.getGatewayTxnRef(),
                        payment.getPaymentPurpose().name(),
                        now));
        audit.record("PAYMENT_SUCCEEDED", "Payment", payment.getId(), null);
    }

    private void failPayment(Payment payment, String rawJson, String reason) {
        payment.markFailed(rawJson);
        paymentRepository.save(payment);
        outbox.record(
                "Payment",
                payment.getId(),
                "payment.failed",
                new PaymentFailedEvent(
                        payment.getId(),
                        payment.getBookingId(),
                        payment.getCustomerId(),
                        payment.getAmountVnd(),
                        payment.getGateway().name(),
                        reason));
        audit.record("PAYMENT_FAILED", "Payment", payment.getId(), null);
    }

    private boolean isIpAllowed(String clientIp) {
        if (properties.vnpayAllowedIps() == null || properties.vnpayAllowedIps().isBlank()) {
            return true;
        }
        Set<String> allowed = Arrays.stream(properties.vnpayAllowedIps().split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
        return allowed.isEmpty() || (clientIp != null && allowed.contains(clientIp));
    }
}
