package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.client.EInvoiceProvider;
import vn.homecare.payment.dto.response.InvoiceResponse;
import vn.homecare.payment.entity.Invoice;
import vn.homecare.payment.entity.Payment;
import vn.homecare.payment.mapper.PaymentMapper;
import vn.homecare.payment.repository.InvoiceRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.InvoiceService;

@Service
public class InvoiceServiceImpl implements InvoiceService {

    private static final DateTimeFormatter INV_MONTH =
            DateTimeFormatter.ofPattern("yyyyMM").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final InvoiceRepository invoiceRepository;
    private final EInvoiceProvider eInvoiceProvider;
    private final PaymentMapper paymentMapper;
    private final Clock clock;

    public InvoiceServiceImpl(
            InvoiceRepository invoiceRepository,
            EInvoiceProvider eInvoiceProvider,
            PaymentMapper paymentMapper,
            Clock clock) {
        this.invoiceRepository = invoiceRepository;
        this.eInvoiceProvider = eInvoiceProvider;
        this.paymentMapper = paymentMapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void issueForPayment(Payment payment, String companyName, String taxCode, String address, String email) {
        if (invoiceRepository.findByPaymentId(payment.getId()).isPresent()) {
            return;
        }
        Instant now = Instant.now(clock);
        long seq = invoiceRepository.nextInvoiceSequence();
        String invoiceNumber = String.format("INV-%s-%06d", INV_MONTH.format(now), seq);
        EInvoiceProvider.EInvoiceIssueResult issued = eInvoiceProvider.issueInvoice(
                invoiceNumber, payment.getAmountVnd(), companyName, taxCode, address, email);
        invoiceRepository.save(new Invoice(
                UuidV7.next(now),
                payment.getId(),
                payment.getCustomerId(),
                invoiceNumber,
                issued.fileKey(),
                issued.eInvoiceRef(),
                companyName,
                taxCode,
                address,
                email,
                payment.getAmountVnd(),
                now));
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(Jwt jwt, UUID invoiceId) {
        Invoice invoice = invoiceRepository
                .findById(invoiceId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "INVOICE_NOT_FOUND", "Không tìm thấy hóa đơn."));
        UUID actorId = PaymentActor.accountId(jwt);
        boolean isAccountantOrAdmin = PaymentActor.hasRole(jwt, "ACCOUNTANT") || PaymentActor.hasRole(jwt, "ADMIN");
        if (!isAccountantOrAdmin && !invoice.getCustomerId().equals(actorId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền xem hóa đơn này.");
        }
        return paymentMapper.toInvoice(invoice);
    }
}
