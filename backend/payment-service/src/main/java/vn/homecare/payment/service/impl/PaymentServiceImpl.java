package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.client.BookingAmountClient;
import vn.homecare.payment.client.BookingAmountView;
import vn.homecare.payment.client.BookingShiftView;
import vn.homecare.payment.client.MomoGateway;
import vn.homecare.payment.client.PaymentClientExecutor;
import vn.homecare.payment.client.PaymentGateway;
import vn.homecare.payment.client.VnpayGateway;
import vn.homecare.payment.config.PaymentProperties;
import vn.homecare.payment.dto.request.CreateAdditionalPaymentRequest;
import vn.homecare.payment.dto.request.CreatePaymentRequest;
import vn.homecare.payment.dto.request.CreateTipRequest;
import vn.homecare.payment.dto.request.PaymentSearchRequest;
import vn.homecare.payment.dto.response.PaymentHistoryResponse;
import vn.homecare.payment.dto.response.PaymentRedirectResponse;
import vn.homecare.payment.entity.Invoice;
import vn.homecare.payment.entity.Payment;
import vn.homecare.payment.entity.PaymentGatewayType;
import vn.homecare.payment.entity.PaymentPurpose;
import vn.homecare.payment.entity.PaymentStatus;
import vn.homecare.payment.event.AccountDeletionObjectedEvent;
import vn.homecare.payment.mapper.PaymentMapper;
import vn.homecare.payment.repository.InvoiceRepository;
import vn.homecare.payment.repository.PaymentRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.PaymentService;
import vn.homecare.payment.service.WalletService;

/**
 * Payment initiation (authoritative amount from booking-service), tips and account-deletion guard (US-10-001, 010, 011).
 */
@Service
public class PaymentServiceImpl implements PaymentService {

    private static final Set<PaymentStatus> ACTIVE_PAID =
            Set.of(PaymentStatus.SUCCEEDED, PaymentStatus.PARTIALLY_REFUNDED);

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final BookingAmountClient bookingAmountClient;
    private final PaymentClientExecutor clientExecutor;
    private final VnpayGateway vnpayGateway;
    private final MomoGateway momoGateway;
    private final WalletService walletService;
    private final PaymentMapper paymentMapper;
    private final PaymentProperties properties;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public PaymentServiceImpl(
            PaymentRepository paymentRepository,
            InvoiceRepository invoiceRepository,
            BookingAmountClient bookingAmountClient,
            PaymentClientExecutor clientExecutor,
            VnpayGateway vnpayGateway,
            MomoGateway momoGateway,
            WalletService walletService,
            PaymentMapper paymentMapper,
            PaymentProperties properties,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            Clock clock) {
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.bookingAmountClient = bookingAmountClient;
        this.clientExecutor = clientExecutor;
        this.vnpayGateway = vnpayGateway;
        this.momoGateway = momoGateway;
        this.walletService = walletService;
        this.paymentMapper = paymentMapper;
        this.properties = properties;
        this.outbox = outbox;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PaymentRedirectResponse createPayment(Jwt jwt, CreatePaymentRequest request, String clientIp) {
        BookingAmountView booking = fetchBooking(request.bookingId());
        if (!"PENDING_PAYMENT".equals(booking.status()) || booking.totalVnd() <= 0) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "BOOKING_NOT_PAYABLE",
                    "Đơn đặt lịch không ở trạng thái chờ thanh toán.");
        }
        UUID actorId = PaymentActor.accountId(jwt);
        boolean isDispatcher = PaymentActor.hasRole(jwt, "DISPATCHER");
        if (!isDispatcher && !booking.customerId().equals(actorId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Đơn không thuộc tài khoản của bạn.");
        }
        if (paymentRepository.existsByBookingIdAndPaymentPurposeAndStatusIn(
                booking.id(), PaymentPurpose.BOOKING, ACTIVE_PAID)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "BOOKING_ALREADY_PAID", "Đơn này đã được thanh toán thành công.");
        }

        return persistAndSign(
                booking.id(),
                booking.customerId(),
                PaymentGatewayType.valueOf(request.gateway()),
                booking.totalVnd(),
                PaymentPurpose.BOOKING,
                null,
                null,
                "Thanh toan don " + booking.bookingCode(),
                request.returnUrl(),
                clientIp);
    }

    @Override
    @Transactional
    public PaymentRedirectResponse createAdditionalPayment(
            Jwt jwt, UUID bookingId, CreateAdditionalPaymentRequest request, String clientIp) {
        BookingAmountView booking = fetchBooking(bookingId);
        UUID actorId = PaymentActor.accountId(jwt);
        if (!booking.customerId().equals(actorId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Đơn không thuộc tài khoản của bạn.");
        }
        return persistAndSign(
                bookingId,
                actorId,
                PaymentGatewayType.valueOf(request.gateway()),
                request.amountVnd(),
                PaymentPurpose.ADDITIONAL,
                null,
                request.shiftId(),
                "Thanh toan bo sung don " + booking.bookingCode(),
                request.returnUrl(),
                clientIp);
    }

    @Override
    @Transactional
    public PaymentRedirectResponse createTip(Jwt jwt, CreateTipRequest request, String clientIp) {
        BookingShiftView shift = clientExecutor.execute(
                "booking-service",
                () -> bookingAmountClient.getShift(request.shiftId()),
                "SHIFT_NOT_FOUND",
                "Không tìm thấy ca chăm sóc.",
                "BOOKING_SERVICE_UNAVAILABLE",
                "Không thể kết nối tới dịch vụ đặt lịch lúc này.");
        UUID actorId = PaymentActor.accountId(jwt);
        if (!shift.customerId().equals(actorId) || !shift.bookingId().equals(request.bookingId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền tip cho ca này.");
        }
        if (shift.caregiverId() == null) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "CAREGIVER_NOT_ASSIGNED", "Ca chưa có nhân viên nhận.");
        }
        Instant now = Instant.now(clock);
        if (shift.endAt() != null
                && Duration.between(shift.endAt(), now).toDays() > properties.tipWindowDaysOrDefault()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "TIP_WINDOW_CLOSED",
                    "Chỉ được gửi tip trong vòng " + properties.tipWindowDaysOrDefault()
                            + " ngày sau khi hoàn thành ca.");
        }

        return persistAndSign(
                request.bookingId(),
                actorId,
                PaymentGatewayType.valueOf(request.gateway()),
                request.amountVnd(),
                PaymentPurpose.TIP,
                shift.effectiveCaregiverAccountId(),
                shift.id(),
                "Tip nhan vien ca " + shift.shiftCode(),
                request.returnUrl(),
                clientIp);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentHistoryResponse> listMyPayments(Jwt jwt, PaymentSearchRequest request) {
        UUID customerId = PaymentActor.accountId(jwt);
        List<PaymentStatus> statuses = (request != null
                        && request.status() != null
                        && !request.status().isBlank())
                ? List.of(PaymentStatus.valueOf(request.status()))
                : List.of();
        PageRequest pageable = PageRequest.of(
                request == null ? 0 : request.pageOrDefault(),
                request == null ? 20 : request.sizeOrDefault(),
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Payment> page = paymentRepository.searchByCustomer(customerId, statuses.isEmpty(), statuses, pageable);
        Map<UUID, UUID> invoicesByPayment = page.getContent().stream()
                .map(p -> invoiceRepository.findByPaymentId(p.getId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toMap(Invoice::getPaymentId, Invoice::getId));
        return page.map(p -> paymentMapper.toHistory(p, invoicesByPayment.get(p.getId())));
    }

    @Override
    @Transactional
    public void handleAccountDeletionRequested(UUID accountId) {
        if (walletService.hasNonZeroBalance(accountId)) {
            outbox.record(
                    "Wallet",
                    accountId,
                    "account.deletion-objected",
                    new AccountDeletionObjectedEvent(accountId, "payment-service", "WALLET_NOT_EMPTY"));
        }
    }

    private BookingAmountView fetchBooking(UUID bookingId) {
        return clientExecutor.execute(
                "booking-service",
                () -> bookingAmountClient.getBooking(bookingId),
                "BOOKING_NOT_FOUND",
                "Không tìm thấy đơn đặt lịch.",
                "BOOKING_SERVICE_UNAVAILABLE",
                "Không thể kết nối tới dịch vụ đặt lịch lúc này.");
    }

    private PaymentRedirectResponse persistAndSign(
            UUID bookingId,
            UUID customerId,
            PaymentGatewayType gatewayType,
            long amountVnd,
            PaymentPurpose purpose,
            UUID targetCaregiverId,
            UUID shiftId,
            String orderInfo,
            String returnUrl,
            String clientIp) {
        Instant now = Instant.now(clock);
        UUID paymentId = UuidV7.next(now);
        String txnRef = "HC" + Long.toHexString(now.toEpochMilli()).toUpperCase()
                + paymentId.toString().substring(0, 8).toUpperCase();

        PaymentGateway gateway = gatewayType == PaymentGatewayType.VNPAY ? vnpayGateway : momoGateway;
        PaymentGateway.GatewayPaymentResult gwResult = gateway.createPaymentUrl(
                new PaymentGateway.GatewayPaymentCommand(txnRef, amountVnd, orderInfo, returnUrl, clientIp));

        Payment payment = new Payment(
                paymentId,
                bookingId,
                customerId,
                gatewayType,
                txnRef,
                amountVnd,
                purpose,
                targetCaregiverId,
                shiftId,
                gwResult.paymentUrl());
        paymentRepository.save(payment);
        audit.record("PAYMENT_INITIATED", "Payment", paymentId, null);

        return new PaymentRedirectResponse(
                paymentId, gatewayType.name(), txnRef, amountVnd, purpose.name(), gwResult.paymentUrl());
    }
}
