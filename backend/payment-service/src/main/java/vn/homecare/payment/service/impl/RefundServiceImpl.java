package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.client.MomoGateway;
import vn.homecare.payment.client.PaymentGateway;
import vn.homecare.payment.client.VnpayGateway;
import vn.homecare.payment.config.PaymentProperties;
import vn.homecare.payment.dto.request.CreateManualRefundRequest;
import vn.homecare.payment.dto.response.LedgerPosting;
import vn.homecare.payment.dto.response.RefundResponse;
import vn.homecare.payment.entity.Payment;
import vn.homecare.payment.entity.PaymentGatewayType;
import vn.homecare.payment.entity.PaymentPurpose;
import vn.homecare.payment.entity.PaymentStatus;
import vn.homecare.payment.entity.Refund;
import vn.homecare.payment.entity.RefundStatus;
import vn.homecare.payment.entity.RefundType;
import vn.homecare.payment.event.PaymentRefundedEvent;
import vn.homecare.payment.mapper.PaymentMapper;
import vn.homecare.payment.repository.PaymentRepository;
import vn.homecare.payment.repository.RefundRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.LedgerService;
import vn.homecare.payment.service.RefundService;
import vn.homecare.payment.service.RevenueSplitService;

/**
 * Automatic event-driven refunds and dual-approved manual refunds with strict remaining-balance guard
 * (US-10-002, US-10-009, API-SV11-016, API-SV11-017, R-35).
 */
@Service
public class RefundServiceImpl implements RefundService {

    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;
    private final VnpayGateway vnpayGateway;
    private final MomoGateway momoGateway;
    private final LedgerService ledgerService;
    private final RevenueSplitService revenueSplitService;
    private final PaymentMapper paymentMapper;
    private final PaymentProperties properties;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public RefundServiceImpl(
            RefundRepository refundRepository,
            PaymentRepository paymentRepository,
            VnpayGateway vnpayGateway,
            MomoGateway momoGateway,
            LedgerService ledgerService,
            RevenueSplitService revenueSplitService,
            PaymentMapper paymentMapper,
            PaymentProperties properties,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            Clock clock) {
        this.refundRepository = refundRepository;
        this.paymentRepository = paymentRepository;
        this.vnpayGateway = vnpayGateway;
        this.momoGateway = momoGateway;
        this.ledgerService = ledgerService;
        this.revenueSplitService = revenueSplitService;
        this.paymentMapper = paymentMapper;
        this.properties = properties;
        this.outbox = outbox;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void processAutoRefundForBooking(UUID bookingId, long refundAmountVnd, String reason) {
        if (refundAmountVnd <= 0) {
            return;
        }
        List<Payment> payments = paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId).stream()
                .filter(p -> p.getPaymentPurpose() != PaymentPurpose.TIP)
                .filter(p ->
                        p.getStatus() == PaymentStatus.SUCCEEDED || p.getStatus() == PaymentStatus.PARTIALLY_REFUNDED)
                .toList();
        if (payments.isEmpty()) {
            return;
        }
        long remainingToRefund = refundAmountVnd;
        Instant now = Instant.now(clock);
        for (Payment payment : payments) {
            if (remainingToRefund <= 0) {
                break;
            }
            long cap = Math.min(remainingToRefund, payment.remainingRefundableVnd());
            if (cap <= 0) {
                continue;
            }
            Refund refund = new Refund(
                    UuidV7.next(now),
                    payment.getId(),
                    bookingId,
                    cap,
                    reason,
                    RefundType.AUTO,
                    RefundStatus.PENDING,
                    null);
            executeGatewayRefund(payment, refund, now);
            remainingToRefund -= cap;
        }
    }

    @Override
    @Transactional
    public RefundResponse createManualRefund(Jwt jwt, CreateManualRefundRequest request) {
        Payment payment = paymentRepository
                .findById(request.paymentId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Không tìm thấy giao dịch thanh toán."));
        if (payment.getStatus() != PaymentStatus.SUCCEEDED && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "PAYMENT_NOT_REFUNDABLE",
                    "Chỉ hoàn được giao dịch đã thanh toán thành công.");
        }
        if (request.amountVnd() > payment.remainingRefundableVnd()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "REFUND_EXCEEDS_PAID",
                    "Số tiền hoàn vượt quá số còn lại đã thu (" + payment.remainingRefundableVnd() + " đ).");
        }

        Instant now = Instant.now(clock);
        UUID creatorId = PaymentActor.accountId(jwt);
        Refund refund = refundRepository.save(new Refund(
                UuidV7.next(now),
                payment.getId(),
                payment.getBookingId(),
                request.amountVnd(),
                request.reason().trim(),
                RefundType.MANUAL,
                RefundStatus.PENDING,
                creatorId));
        audit.record("MANUAL_REFUND_CREATED", "Refund", refund.getId(), null);
        return paymentMapper.toRefund(refund);
    }

    @Override
    @Transactional
    public RefundResponse approveManualRefund(Jwt jwt, UUID refundId) {
        Refund refund = refundRepository
                .findById(refundId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "REFUND_NOT_FOUND", "Không tìm thấy lệnh hoàn."));
        UUID approverId = PaymentActor.accountId(jwt);
        boolean needsDual = refund.getAmountVnd() > properties.dualApprovalThresholdOrDefault();

        if (refund.getStatus() == RefundStatus.PENDING) {
            if (approverId.equals(refund.getCreatedBy())) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN, "SAME_APPROVER", "Người tạo hoàn tiền không thể tự duyệt.");
            }
            refund.approveFirst(approverId, needsDual);
        } else if (refund.getStatus() == RefundStatus.PENDING_SECOND_APPROVAL) {
            if (approverId.equals(refund.getCreatedBy()) || approverId.equals(refund.getApprovedBy())) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN,
                        "SAME_APPROVER",
                        "Hoàn tiền > ngưỡng yêu cầu kế toán thứ 2 khác người tạo và người duyệt 1.");
            }
            refund.approveSecond(approverId);
        } else {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "INVALID_REFUND_STATE", "Lệnh hoàn tiền không ở trạng thái chờ duyệt.");
        }

        if (refund.getStatus() == RefundStatus.APPROVED) {
            Payment payment = paymentRepository
                    .findById(refund.getPaymentId())
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Không tìm thấy giao dịch gốc."));
            if (refund.getAmountVnd() > payment.remainingRefundableVnd()) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT, "REFUND_EXCEEDS_PAID", "Tổng hoàn vượt quá số tiền đã thu.");
            }
            executeGatewayRefund(payment, refund, Instant.now(clock));
        } else {
            refundRepository.save(refund);
        }
        audit.record("MANUAL_REFUND_APPROVED", "Refund", refundId, null);
        return paymentMapper.toRefund(refund);
    }

    @Override
    @Transactional
    public int retryFailedRefunds() {
        List<Refund> failed = refundRepository.findByStatus(RefundStatus.FAILED);
        int retried = 0;
        Instant now = Instant.now(clock);
        for (Refund refund : failed) {
            if (refund.getRefundType() != RefundType.AUTO) {
                continue;
            }
            Payment payment = paymentRepository.findById(refund.getPaymentId()).orElse(null);
            if (payment == null || refund.getAmountVnd() > payment.remainingRefundableVnd()) {
                continue;
            }
            executeGatewayRefund(payment, refund, now);
            retried++;
        }
        return retried;
    }

    private void executeGatewayRefund(Payment payment, Refund refund, Instant now) {
        PaymentGateway gateway = payment.getGateway() == PaymentGatewayType.VNPAY ? vnpayGateway : momoGateway;
        PaymentGateway.GatewayRefundResult gwRes =
                gateway.refund(payment.getGatewayTxnRef(), refund.getAmountVnd(), refund.getReason());
        if (!gwRes.succeeded()) {
            refund.markFailed(now);
            refundRepository.save(refund);
            return;
        }
        revenueSplitService.reverseForRefund(payment.getBookingId(), refund.getAmountVnd(), refund.getReason());
        payment.applyRefund(refund.getAmountVnd());
        paymentRepository.save(payment);

        refund.markSucceeded(gwRes.gatewayRefundRef(), now);
        refundRepository.save(refund);

        ledgerService.recordJournal(
                "REFUND",
                refund.getId(),
                "Refund for booking " + payment.getBookingId() + ": " + refund.getReason(),
                List.of(
                        LedgerPosting.debit("ESCROW", refund.getAmountVnd()),
                        LedgerPosting.credit("CASH_CLEARING", refund.getAmountVnd())));
        outbox.record(
                "Refund",
                refund.getId(),
                "payment.refunded",
                new PaymentRefundedEvent(
                        refund.getId(),
                        payment.getId(),
                        payment.getBookingId(),
                        payment.getCustomerId(),
                        refund.getAmountVnd(),
                        refund.getRefundType().name(),
                        refund.getReason(),
                        now));
    }
}
