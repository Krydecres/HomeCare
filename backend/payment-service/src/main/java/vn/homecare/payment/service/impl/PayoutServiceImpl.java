package vn.homecare.payment.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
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
import vn.homecare.payment.client.AffiliationContractResponse;
import vn.homecare.payment.client.CaregiverAffiliationClient;
import vn.homecare.payment.client.PaymentClientExecutor;
import vn.homecare.payment.config.PaymentProperties;
import vn.homecare.payment.dto.request.CreatePayoutRequest;
import vn.homecare.payment.dto.request.PayoutSearchRequest;
import vn.homecare.payment.dto.response.LedgerPosting;
import vn.homecare.payment.dto.response.PayoutResponse;
import vn.homecare.payment.entity.BankAccount;
import vn.homecare.payment.entity.Payout;
import vn.homecare.payment.entity.PayoutStatus;
import vn.homecare.payment.entity.Wallet;
import vn.homecare.payment.entity.WalletOwnerType;
import vn.homecare.payment.mapper.PayoutMapper;
import vn.homecare.payment.repository.BankAccountRepository;
import vn.homecare.payment.repository.PayoutRepository;
import vn.homecare.payment.repository.WalletRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.LedgerService;
import vn.homecare.payment.service.PayoutService;
import vn.homecare.payment.service.WalletService;

/**
 * Caregiver payout withdrawal enforcement (>= 100k VND, 1/day, verified bank account, 24h lock, fraud check)
 * and accountant listing (US-10-006, API-SV11-011, API-SV11-012).
 */
@Service
public class PayoutServiceImpl implements PayoutService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final PayoutRepository payoutRepository;
    private final WalletService walletService;
    private final WalletRepository walletRepository;
    private final BankAccountRepository bankAccountRepository;
    private final CaregiverAffiliationClient affiliationClient;
    private final PaymentClientExecutor clientExecutor;
    private final LedgerService ledgerService;
    private final PayoutMapper payoutMapper;
    private final PaymentProperties properties;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public PayoutServiceImpl(
            PayoutRepository payoutRepository,
            WalletService walletService,
            WalletRepository walletRepository,
            BankAccountRepository bankAccountRepository,
            CaregiverAffiliationClient affiliationClient,
            PaymentClientExecutor clientExecutor,
            LedgerService ledgerService,
            PayoutMapper payoutMapper,
            PaymentProperties properties,
            AuditEventRecorder audit,
            Clock clock) {
        this.payoutRepository = payoutRepository;
        this.walletService = walletService;
        this.walletRepository = walletRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.affiliationClient = affiliationClient;
        this.clientExecutor = clientExecutor;
        this.ledgerService = ledgerService;
        this.payoutMapper = payoutMapper;
        this.properties = properties;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PayoutResponse requestPayout(Jwt jwt, CreatePayoutRequest request) {
        if (!PaymentActor.hasStepUpVerification(jwt)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "STEP_UP_REQUIRED", "Vui lòng xác thực OTP trước khi rút tiền.");
        }

        UUID caregiverAccountId = PaymentActor.accountId(jwt);
        UUID caregiverProfileId = clientExecutor.executeOptional(
                "caregiver-service",
                () -> affiliationClient.getCaregiverIdByAccountId(caregiverAccountId),
                "CAREGIVER_SERVICE_UNAVAILABLE",
                "Không thể kiểm tra trạng thái gian lận của nhân viên lúc này.");
        AffiliationContractResponse affiliation = caregiverProfileId == null
                ? null
                : clientExecutor.executeOptional(
                        "caregiver-service",
                        () -> affiliationClient.getAffiliation(caregiverProfileId),
                        "CAREGIVER_SERVICE_UNAVAILABLE",
                        "Không thể kiểm tra trạng thái gian lận của nhân viên lúc này.");
        if (affiliation != null && affiliation.fraudSuspended()) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "PAYOUT_FROZEN", "Tài khoản đang bị tạm khóa rút tiền do xác minh gian lận.");
        }

        BankAccount bank = bankAccountRepository
                .findByOwnerTypeAndOwnerId(WalletOwnerType.CAREGIVER, caregiverAccountId)
                .filter(BankAccount::isVerified)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "BANK_ACCOUNT_REQUIRED",
                        "Vui lòng liên kết tài khoản ngân hàng đã xác thực."));

        Instant now = Instant.now(clock);
        Wallet wallet = walletService.getOrCreateWallet(WalletOwnerType.CAREGIVER, caregiverAccountId);
        if (wallet.isPayoutLocked(now)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "PAYOUT_LOCKED",
                    "Tài khoản ngân hàng vừa thay đổi; rút tiền bị khóa trong 24 giờ.");
        }
        if (request.amountVnd() < properties.minPayoutVndOrDefault()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "BELOW_MINIMUM",
                    "Số tiền rút tối thiểu là " + properties.minPayoutVndOrDefault() + " đ.");
        }

        LocalDate today = now.atZone(VN_ZONE).toLocalDate();
        Instant dayStart = today.atStartOfDay(VN_ZONE).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(VN_ZONE).toInstant();
        if (payoutRepository.countByWalletIdAndRequestedAtBetween(wallet.getId(), dayStart, dayEnd) >= 1) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "DAILY_LIMIT",
                    "Chỉ được yêu cầu rút tiền tối đa 1 lần mỗi ngày.");
        }
        if (wallet.getAvailableVnd() < request.amountVnd()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "INSUFFICIENT_BALANCE", "Số dư khả dụng không đủ.");
        }

        wallet.holdForPayout(request.amountVnd());
        walletRepository.save(wallet);

        Payout saved = payoutRepository.save(new Payout(UuidV7.next(now), wallet.getId(), request.amountVnd(), now));
        ledgerService.recordJournal(
                "PAYOUT_REQUEST",
                saved.getId(),
                "Reserve payout to bank ****" + bank.getAccountLast4(),
                List.of(
                        LedgerPosting.debit("CAREGIVER_AVAILABLE", request.amountVnd()),
                        LedgerPosting.credit("PAYOUT_RESERVED", request.amountVnd())));
        audit.record("PAYOUT_REQUESTED", "Payout", saved.getId(), null);
        return payoutMapper.toPayout(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PayoutResponse> searchPayouts(PayoutSearchRequest request) {
        List<PayoutStatus> statuses = (request != null
                        && request.status() != null
                        && !request.status().isBlank())
                ? List.of(PayoutStatus.valueOf(request.status()))
                : List.of();
        PageRequest pageable = PageRequest.of(
                request == null ? 0 : request.pageOrDefault(),
                request == null ? 20 : request.sizeOrDefault(),
                Sort.by(Sort.Direction.DESC, "requestedAt"));
        return payoutRepository
                .searchPayouts(statuses.isEmpty(), statuses, pageable)
                .map(payoutMapper::toPayout);
    }
}
