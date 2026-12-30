package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;
import vn.homecare.payment.client.AffiliationContractResponse;
import vn.homecare.payment.client.BookingAmountClient;
import vn.homecare.payment.client.BookingShiftView;
import vn.homecare.payment.client.CaregiverAffiliationClient;
import vn.homecare.payment.client.CatalogPolicyClient;
import vn.homecare.payment.client.PaymentClientExecutor;
import vn.homecare.payment.client.PolicyVersionView;
import vn.homecare.payment.config.PaymentProperties;
import vn.homecare.payment.dto.response.EarningEstimateResponse;
import vn.homecare.payment.dto.response.LedgerPosting;
import vn.homecare.payment.entity.EarningLine;
import vn.homecare.payment.entity.EarningStatus;
import vn.homecare.payment.entity.PartnerSettlement;
import vn.homecare.payment.entity.Wallet;
import vn.homecare.payment.entity.WalletOwnerType;
import vn.homecare.payment.repository.EarningLineRepository;
import vn.homecare.payment.repository.PartnerSettlementRepository;
import vn.homecare.payment.repository.WalletRepository;
import vn.homecare.payment.service.LedgerService;
import vn.homecare.payment.service.RevenueSplitService;
import vn.homecare.payment.service.TaxWithholdingService;
import vn.homecare.payment.service.WalletService;

/**
 * 3-way split engine (caregiver / partner hospital / platform + PIT tax) with balanced double-entry journals
 * (US-10-003, US-10-015, OQ-005, OQ-041).
 */
@Service
public class RevenueSplitServiceImpl implements RevenueSplitService {

    private static final DateTimeFormatter PERIOD_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final BookingAmountClient bookingAmountClient;
    private final CatalogPolicyClient catalogPolicyClient;
    private final CaregiverAffiliationClient affiliationClient;
    private final PaymentClientExecutor clientExecutor;
    private final EarningLineRepository earningLineRepository;
    private final WalletService walletService;
    private final WalletRepository walletRepository;
    private final PartnerSettlementRepository settlementRepository;
    private final TaxWithholdingService taxWithholdingService;
    private final LedgerService ledgerService;
    private final PaymentProperties properties;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public EarningEstimateResponse estimate(long grossVnd, UUID caregiverId) {
        if (grossVnd <= 0 || caregiverId == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_EARNING_ESTIMATE", "Giá ca và mã nhân viên không hợp lệ.");
        }
        PolicyVersionView policy = clientExecutor.execute(
                "catalog-service",
                catalogPolicyClient::getActivePolicy,
                "POLICY_NOT_FOUND",
                "Không tìm thấy chính sách hoa hồng đang áp dụng.",
                "CATALOG_SERVICE_UNAVAILABLE",
                "Không thể kết nối dịch vụ danh mục.");
        AffiliationContractResponse affiliation = clientExecutor.executeOptional(
                "caregiver-service",
                () -> affiliationClient.getAffiliation(caregiverId),
                "CAREGIVER_SERVICE_UNAVAILABLE",
                "Không thể kết nối dịch vụ hồ sơ nhân viên.");
        String level =
                affiliation != null && affiliation.caregiverLevel() != null ? affiliation.caregiverLevel() : "C3";
        int commissionBps = resolveCommissionBps(policy, level);
        long commissionVnd = Math.round(grossVnd * (commissionBps / 10_000.0));
        long preTaxVnd = grossVnd - commissionVnd;
        long taxVnd = properties.taxWithholdingEnabled()
                ? Math.round(preTaxVnd * (properties.taxWithholdingBps() / 10_000.0))
                : 0L;
        return new EarningEstimateResponse(grossVnd, commissionVnd, taxVnd, preTaxVnd - taxVnd);
    }

    public RevenueSplitServiceImpl(
            BookingAmountClient bookingAmountClient,
            CatalogPolicyClient catalogPolicyClient,
            CaregiverAffiliationClient affiliationClient,
            PaymentClientExecutor clientExecutor,
            EarningLineRepository earningLineRepository,
            WalletService walletService,
            WalletRepository walletRepository,
            PartnerSettlementRepository settlementRepository,
            TaxWithholdingService taxWithholdingService,
            LedgerService ledgerService,
            PaymentProperties properties,
            Clock clock) {
        this.bookingAmountClient = bookingAmountClient;
        this.catalogPolicyClient = catalogPolicyClient;
        this.affiliationClient = affiliationClient;
        this.clientExecutor = clientExecutor;
        this.earningLineRepository = earningLineRepository;
        this.walletService = walletService;
        this.walletRepository = walletRepository;
        this.settlementRepository = settlementRepository;
        this.taxWithholdingService = taxWithholdingService;
        this.ledgerService = ledgerService;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void recordShiftCompletion(UUID shiftId, Instant completedAt) {
        if (!earningLineRepository.findByShiftId(shiftId).isEmpty()) {
            return;
        }
        BookingShiftView shift = clientExecutor.execute(
                "booking-service",
                () -> bookingAmountClient.getShift(shiftId),
                "SHIFT_NOT_FOUND",
                "Không tìm thấy ca chăm sóc.",
                "BOOKING_SERVICE_UNAVAILABLE",
                "Không thể lấy thông tin ca từ dịch vụ đặt lịch.");
        if (shift.caregiverId() == null || shift.priceVnd() <= 0) {
            return;
        }

        PolicyVersionView policy = clientExecutor.execute(
                "catalog-service",
                catalogPolicyClient::getActivePolicy,
                "POLICY_NOT_FOUND",
                "Không tìm thấy chính sách hoa hồng đang áp dụng.",
                "CATALOG_SERVICE_UNAVAILABLE",
                "Không thể kết nối dịch vụ danh mục.");
        AffiliationContractResponse affiliation = clientExecutor.executeOptional(
                "caregiver-service",
                () -> affiliationClient.getAffiliation(shift.caregiverId()),
                "CAREGIVER_SERVICE_UNAVAILABLE",
                "Không thể kết nối dịch vụ hồ sơ nhân viên.");

        String level =
                affiliation != null && affiliation.caregiverLevel() != null ? affiliation.caregiverLevel() : "C3";
        int commissionBps = resolveCommissionBps(policy, level);
        UUID partnerOrgId = affiliation != null ? affiliation.partnerOrgId() : null;
        String partnerOrgName = affiliation != null ? affiliation.partnerOrgName() : null;
        int defaultHospitalBps = policy != null && policy.defaultHospitalShareBps() > 0
                ? policy.defaultHospitalShareBps()
                : properties.defaultPartnerShareBpsOrDefault();
        int partnerBps = partnerOrgId == null
                ? 0
                : (affiliation.partnerShareBps() != null ? affiliation.partnerShareBps() : defaultHospitalBps);

        if (partnerBps > commissionBps) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "INVALID_PARTNER_SHARE",
                    "Tỷ lệ bệnh viện (" + partnerBps + " bps) không được vượt hoa hồng nền tảng (" + commissionBps
                            + " bps).");
        }

        long grossVnd = shift.priceVnd();
        long commissionVnd = Math.round(grossVnd * (commissionBps / 10_000.0));
        long partnerShareVnd =
                partnerOrgId == null ? 0L : Math.min(commissionVnd, Math.round(grossVnd * (partnerBps / 10_000.0)));
        long platformCommissionVnd = commissionVnd - partnerShareVnd;
        long incentiveVnd = Math.max(0L, shift.incentiveVnd());
        long preTaxCaregiverVnd = Math.addExact(grossVnd - commissionVnd, incentiveVnd);
        long taxVnd = properties.taxWithholdingEnabled()
                ? Math.round(preTaxCaregiverVnd * (properties.taxWithholdingBps() / 10_000.0))
                : 0L;
        long caregiverNetVnd = preTaxCaregiverVnd - taxVnd;

        Instant effectiveCompleted = completedAt != null ? completedAt : Instant.now(clock);
        Instant availableAt = effectiveCompleted.plus(properties.earningReleaseHoursOrDefault(), ChronoUnit.HOURS);

        UUID caregiverWalletOwnerId = shift.caregiverAccountId() != null
                ? shift.caregiverAccountId()
                : (affiliation != null && affiliation.caregiverAccountId() != null
                        ? affiliation.caregiverAccountId()
                        : shift.caregiverId());

        Wallet caregiverWallet = walletService.getOrCreateWallet(WalletOwnerType.CAREGIVER, caregiverWalletOwnerId);
        caregiverWallet.addPending(caregiverNetVnd);
        walletRepository.save(caregiverWallet);

        earningLineRepository.save(new EarningLine(
                UuidV7.next(effectiveCompleted),
                caregiverWallet.getId(),
                shift.bookingId(),
                shift.id(),
                shift.shiftCode(),
                caregiverWalletOwnerId,
                partnerOrgId,
                partnerOrgName,
                grossVnd,
                commissionVnd,
                partnerShareVnd,
                taxVnd,
                caregiverNetVnd,
                incentiveVnd,
                EarningStatus.PENDING,
                availableAt,
                effectiveCompleted));

        List<LedgerPosting> postings = new ArrayList<>();
        postings.add(LedgerPosting.debit("ESCROW", grossVnd));
        if (incentiveVnd > 0) {
            postings.add(LedgerPosting.debit("PLATFORM_INCENTIVE", incentiveVnd));
        }
        postings.add(LedgerPosting.credit("CAREGIVER_PENDING", caregiverNetVnd));

        if (partnerOrgId != null && partnerShareVnd > 0) {
            Wallet partnerWallet = walletService.getOrCreateWallet(WalletOwnerType.PARTNER_ORG, partnerOrgId);
            partnerWallet.addPending(partnerShareVnd);
            walletRepository.save(partnerWallet);

            String period = PERIOD_FMT.format(effectiveCompleted);
            PartnerSettlement settlement = settlementRepository
                    .findByPartnerOrgIdAndPeriod(partnerOrgId, period)
                    .orElseGet(
                            () -> new PartnerSettlement(UuidV7.next(effectiveCompleted), partnerOrgId, period, 0, 0L));
            settlement.addShiftShare(partnerShareVnd);
            settlementRepository.save(settlement);

            postings.add(LedgerPosting.credit("PARTNER_PENDING", partnerShareVnd));
        }
        if (platformCommissionVnd > 0) {
            postings.add(LedgerPosting.credit("PLATFORM_COMMISSION", platformCommissionVnd));
        }
        if (taxVnd > 0) {
            postings.add(LedgerPosting.credit("TAX_PAYABLE", taxVnd));
            taxWithholdingService.recordWithholding(
                    caregiverWalletOwnerId, effectiveCompleted, preTaxCaregiverVnd, taxVnd);
        }

        ledgerService.recordJournal(
                "SHIFT_SPLIT", shift.id(), "3-way revenue split for shift " + shift.shiftCode(), postings);
    }

    @Override
    @Transactional
    public void reverseForRefund(UUID bookingId, long refundAmountVnd, String reason) {
        List<EarningLine> lines = earningLineRepository.findByBookingId(bookingId);
        if (lines.isEmpty()) {
            return;
        }
        for (EarningLine line : lines) {
            Wallet caregiverWallet = walletService.getOrCreateWallet(WalletOwnerType.CAREGIVER, line.getCaregiverId());
            caregiverWallet.reverseBalance(line.getNetVnd());
            walletRepository.save(caregiverWallet);

            List<LedgerPosting> reversal = new ArrayList<>();
            if (line.getNetVnd() > 0) {
                reversal.add(LedgerPosting.debit("CAREGIVER_PENDING", line.getNetVnd()));
            }
            if (line.getPartnerOrgId() != null && line.getPartnerShareVnd() > 0) {
                Wallet partnerWallet =
                        walletService.getOrCreateWallet(WalletOwnerType.PARTNER_ORG, line.getPartnerOrgId());
                partnerWallet.reverseBalance(line.getPartnerShareVnd());
                walletRepository.save(partnerWallet);
                reversal.add(LedgerPosting.debit("PARTNER_PENDING", line.getPartnerShareVnd()));
            }
            long platformPart = line.getCommissionVnd() - line.getPartnerShareVnd();
            if (platformPart > 0) {
                reversal.add(LedgerPosting.debit("PLATFORM_COMMISSION", platformPart));
            }
            if (line.getTaxVnd() > 0) {
                reversal.add(LedgerPosting.debit("TAX_PAYABLE", line.getTaxVnd()));
            }
            reversal.add(LedgerPosting.credit("ESCROW", line.getGrossVnd()));
            if (line.getIncentiveVnd() > 0) {
                reversal.add(LedgerPosting.credit("PLATFORM_INCENTIVE", line.getIncentiveVnd()));
            }
            ledgerService.recordJournal(
                    "SPLIT_REVERSAL", bookingId, "Reverse 3-way split on refund/dispute: " + reason, reversal);
        }
    }

    private static int resolveCommissionBps(PolicyVersionView policy, String level) {
        if (policy != null
                && policy.commissionBpsByLevel() != null
                && policy.commissionBpsByLevel().containsKey(level)) {
            return policy.commissionBpsByLevel().get(level);
        }
        return switch (level) {
            case "C1" -> 2500;
            case "C2" -> 2200;
            case "C3" -> 2000;
            case "C4" -> 1800;
            case "C5" -> 1500;
            default -> 2000;
        };
    }
}
