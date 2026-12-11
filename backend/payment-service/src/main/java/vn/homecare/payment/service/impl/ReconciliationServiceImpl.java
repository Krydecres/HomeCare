package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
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
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.dto.request.ReconciliationExceptionSearchRequest;
import vn.homecare.payment.dto.request.ResolveExceptionRequest;
import vn.homecare.payment.dto.request.RunReconciliationRequest;
import vn.homecare.payment.dto.response.ReconciliationExceptionResponse;
import vn.homecare.payment.dto.response.ReconciliationRunResponse;
import vn.homecare.payment.entity.ExceptionSource;
import vn.homecare.payment.entity.ExceptionStatus;
import vn.homecare.payment.entity.Payment;
import vn.homecare.payment.entity.PaymentGatewayType;
import vn.homecare.payment.entity.PaymentStatus;
import vn.homecare.payment.entity.ReconciliationException;
import vn.homecare.payment.mapper.SettlementMapper;
import vn.homecare.payment.repository.PaymentRepository;
import vn.homecare.payment.repository.ReconciliationExceptionRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.ReconciliationService;

/**
 * Daily gateway transaction reconciliation and accountant exception resolution (US-10-008, API-SV11-018..020).
 */
@Service
public class ReconciliationServiceImpl implements ReconciliationService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final PaymentRepository paymentRepository;
    private final ReconciliationExceptionRepository exceptionRepository;
    private final SettlementMapper settlementMapper;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public ReconciliationServiceImpl(
            PaymentRepository paymentRepository,
            ReconciliationExceptionRepository exceptionRepository,
            SettlementMapper settlementMapper,
            AuditEventRecorder audit,
            Clock clock) {
        this.paymentRepository = paymentRepository;
        this.exceptionRepository = exceptionRepository;
        this.settlementMapper = settlementMapper;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ReconciliationRunResponse runReconciliation(Jwt jwt, RunReconciliationRequest request) {
        ExceptionSource source = ExceptionSource.valueOf(request.source());
        PaymentGatewayType gatewayType = PaymentGatewayType.valueOf(request.source());
        Instant from = request.runDate().atStartOfDay(VN_ZONE).toInstant();
        Instant to = request.runDate().plusDays(1).atStartOfDay(VN_ZONE).toInstant();

        Map<String, Payment> internalByTxnRef =
                paymentRepository.findByStatusAndCreatedAtBetween(PaymentStatus.SUCCEEDED, from, to).stream()
                        .filter(p -> p.getGateway() == gatewayType)
                        .collect(Collectors.toMap(Payment::getGatewayTxnRef, Function.identity()));

        List<RunReconciliationRequest.GatewaySettlementItem> items =
                request.gatewayItems() == null ? List.of() : request.gatewayItems();
        int matched = 0;
        int exceptions = 0;
        Instant now = Instant.now(clock);

        for (RunReconciliationRequest.GatewaySettlementItem item : items) {
            Payment internal = internalByTxnRef.remove(item.gatewayTxnRef());
            if (internal == null) {
                exceptionRepository.save(new ReconciliationException(
                        UuidV7.next(now),
                        request.runDate(),
                        source,
                        "MISSING_INTERNAL",
                        item.gatewayTxnRef(),
                        item.amountVnd()));
                exceptions++;
            } else if (internal.getAmountVnd() != item.amountVnd()) {
                exceptionRepository.save(new ReconciliationException(
                        UuidV7.next(now),
                        request.runDate(),
                        source,
                        "AMOUNT_MISMATCH",
                        item.gatewayTxnRef(),
                        item.amountVnd() - internal.getAmountVnd()));
                exceptions++;
            } else {
                matched++;
            }
        }

        for (Payment missingAtGateway : internalByTxnRef.values()) {
            exceptionRepository.save(new ReconciliationException(
                    UuidV7.next(now),
                    request.runDate(),
                    source,
                    "MISSING_GATEWAY",
                    missingAtGateway.getGatewayTxnRef(),
                    -missingAtGateway.getAmountVnd()));
            exceptions++;
        }

        audit.record("RECONCILIATION_RUN", "Reconciliation", UuidV7.next(now), null);
        return new ReconciliationRunResponse(request.runDate(), source.name(), matched, exceptions);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReconciliationExceptionResponse> searchExceptions(ReconciliationExceptionSearchRequest request) {
        List<ExceptionStatus> statuses = (request != null
                        && request.status() != null
                        && !request.status().isBlank())
                ? List.of(ExceptionStatus.valueOf(request.status()))
                : List.of();
        PageRequest pageable = PageRequest.of(
                request == null ? 0 : request.pageOrDefault(),
                request == null ? 20 : request.sizeOrDefault(),
                Sort.by(Sort.Direction.DESC, "runDate"));
        return exceptionRepository
                .searchByStatus(statuses.isEmpty(), statuses, pageable)
                .map(settlementMapper::toException);
    }

    @Override
    @Transactional
    public ReconciliationExceptionResponse resolveException(
            Jwt jwt, UUID exceptionId, ResolveExceptionRequest request) {
        ReconciliationException ex = exceptionRepository
                .findById(exceptionId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "EXCEPTION_NOT_FOUND", "Không tìm thấy ngoại lệ đối soát."));
        if (ex.getStatus() == ExceptionStatus.RESOLVED) {
            throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_RESOLVED", "Ngoại lệ này đã được xử lý.");
        }
        Instant now = Instant.now(clock);
        ex.resolve(PaymentActor.accountId(jwt), request.resolutionNote().trim(), now);
        exceptionRepository.save(ex);
        audit.record("RECONCILIATION_RESOLVED", "ReconciliationException", exceptionId, null);
        return settlementMapper.toException(ex);
    }
}
