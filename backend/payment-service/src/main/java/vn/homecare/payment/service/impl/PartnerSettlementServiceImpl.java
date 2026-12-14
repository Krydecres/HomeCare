package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.dto.request.ReportSettlementDiscrepancyRequest;
import vn.homecare.payment.dto.response.PartnerSettlementLineResponse;
import vn.homecare.payment.dto.response.PartnerSettlementResponse;
import vn.homecare.payment.dto.response.ReconciliationExceptionResponse;
import vn.homecare.payment.entity.EarningLine;
import vn.homecare.payment.entity.ExceptionSource;
import vn.homecare.payment.entity.PartnerSettlement;
import vn.homecare.payment.entity.ReconciliationException;
import vn.homecare.payment.entity.SettlementStatus;
import vn.homecare.payment.mapper.SettlementMapper;
import vn.homecare.payment.repository.EarningLineRepository;
import vn.homecare.payment.repository.PartnerSettlementRepository;
import vn.homecare.payment.repository.ReconciliationExceptionRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.PartnerSettlementService;

/**
 * Partner hospital monthly settlement review, confirmation & discrepancy reporting without customer PII
 * (US-10-015, API-SV11-023..026).
 */
@Service
public class PartnerSettlementServiceImpl implements PartnerSettlementService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final PartnerSettlementRepository settlementRepository;
    private final EarningLineRepository earningLineRepository;
    private final ReconciliationExceptionRepository exceptionRepository;
    private final SettlementMapper settlementMapper;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public PartnerSettlementServiceImpl(
            PartnerSettlementRepository settlementRepository,
            EarningLineRepository earningLineRepository,
            ReconciliationExceptionRepository exceptionRepository,
            SettlementMapper settlementMapper,
            AuditEventRecorder audit,
            Clock clock) {
        this.settlementRepository = settlementRepository;
        this.earningLineRepository = earningLineRepository;
        this.exceptionRepository = exceptionRepository;
        this.settlementMapper = settlementMapper;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PartnerSettlementResponse> listPartnerSettlements(Jwt jwt, Pageable pageable) {
        UUID partnerOrgId = PaymentActor.partnerOrgId(jwt);
        return settlementRepository
                .findByPartnerOrgIdOrderByPeriodDesc(partnerOrgId, pageable)
                .map(settlementMapper::toSettlement);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PartnerSettlementLineResponse> listSettlementLines(Jwt jwt, String period, Pageable pageable) {
        UUID partnerOrgId = PaymentActor.partnerOrgId(jwt);
        YearMonth ym = parsePeriod(period);
        Instant from = ym.atDay(1).atStartOfDay(VN_ZONE).toInstant();
        Instant to = ym.plusMonths(1).atDay(1).atStartOfDay(VN_ZONE).toInstant();
        return earningLineRepository
                .findPartnerLinesForPeriod(partnerOrgId, from, to, pageable)
                .map(settlementMapper::toSettlementLine);
    }

    @Override
    @Transactional
    public PartnerSettlementResponse confirmSettlement(Jwt jwt, String period) {
        UUID partnerOrgId = PaymentActor.partnerOrgId(jwt);
        YearMonth ym = parsePeriod(period);
        Instant now = Instant.now(clock);
        YearMonth currentMonth = YearMonth.from(now.atZone(VN_ZONE));
        if (!ym.isBefore(currentMonth)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "PERIOD_NOT_CLOSED",
                    "Chỉ xác nhận đối soát sau khi kết thúc tháng.");
        }

        PartnerSettlement settlement = settlementRepository
                .findByPartnerOrgIdAndPeriod(partnerOrgId, period)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SETTLEMENT_NOT_FOUND", "Không có dữ liệu đối soát cho kỳ " + period));
        if (settlement.getStatus() == SettlementStatus.CONFIRMED || settlement.getStatus() == SettlementStatus.PAID) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "SETTLEMENT_ALREADY_CONFIRMED", "Kỳ đối soát đã được xác nhận.");
        }

        settlement.confirm(PaymentActor.accountId(jwt), now);
        settlementRepository.save(settlement);
        audit.record("PARTNER_SETTLEMENT_CONFIRMED", "PartnerSettlement", settlement.getId(), null);
        return settlementMapper.toSettlement(settlement);
    }

    @Override
    @Transactional
    public ReconciliationExceptionResponse reportDiscrepancy(
            Jwt jwt, String period, ReportSettlementDiscrepancyRequest request) {
        UUID partnerOrgId = PaymentActor.partnerOrgId(jwt);
        YearMonth ym = parsePeriod(period);
        PartnerSettlement settlement = settlementRepository
                .findByPartnerOrgIdAndPeriod(partnerOrgId, period)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SETTLEMENT_NOT_FOUND", "Không tìm thấy kỳ đối soát " + period));

        long recordedShare = earningLineRepository.findByShiftId(request.shiftId()).stream()
                .filter(e -> partnerOrgId.equals(e.getPartnerOrgId()))
                .mapToLong(EarningLine::getPartnerShareVnd)
                .sum();

        Instant now = Instant.now(clock);
        settlement.markDisputed();
        settlementRepository.save(settlement);

        ReconciliationException ex = exceptionRepository.save(new ReconciliationException(
                UuidV7.next(now),
                LocalDate.ofInstant(now, VN_ZONE),
                ExceptionSource.PARTNER_REPORT,
                "PARTNER_SETTLEMENT_DISCREPANCY",
                ym + ":" + request.shiftId(),
                request.expectedShareVnd() - recordedShare));
        audit.record("PARTNER_DISCREPANCY_REPORTED", "ReconciliationException", ex.getId(), request.note());
        return settlementMapper.toException(ex);
    }

    private static YearMonth parsePeriod(String period) {
        try {
            return YearMonth.parse(period);
        } catch (RuntimeException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PERIOD", "Định dạng kỳ phải là YYYY-MM.");
        }
    }
}
