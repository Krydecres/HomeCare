package vn.homecare.payment.service.impl;

import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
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
import vn.homecare.payment.dto.request.UpdateBankAccountRequest;
import vn.homecare.payment.dto.response.BankAccountResponse;
import vn.homecare.payment.entity.BankAccount;
import vn.homecare.payment.entity.Wallet;
import vn.homecare.payment.entity.WalletOwnerType;
import vn.homecare.payment.mapper.WalletMapper;
import vn.homecare.payment.repository.BankAccountRepository;
import vn.homecare.payment.repository.WalletRepository;
import vn.homecare.payment.security.PaymentActor;
import vn.homecare.payment.service.BankAccountService;
import vn.homecare.payment.service.WalletService;

/**
 * Caregiver payout bank account management: requires step-up OTP, matches accent-stripped eKYC name,
 * encrypts number/holder with AES-256-GCM, and locks payouts for 24h after change (US-10-005, API-SV11-010).
 */
@Service
public class BankAccountServiceImpl implements BankAccountService {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");

    private final BankAccountRepository bankAccountRepository;
    private final WalletService walletService;
    private final WalletRepository walletRepository;
    private final CaregiverAffiliationClient affiliationClient;
    private final PaymentClientExecutor clientExecutor;
    private final WalletMapper walletMapper;
    private final PaymentProperties properties;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public BankAccountServiceImpl(
            BankAccountRepository bankAccountRepository,
            WalletService walletService,
            WalletRepository walletRepository,
            CaregiverAffiliationClient affiliationClient,
            PaymentClientExecutor clientExecutor,
            WalletMapper walletMapper,
            PaymentProperties properties,
            AuditEventRecorder audit,
            Clock clock) {
        this.bankAccountRepository = bankAccountRepository;
        this.walletService = walletService;
        this.walletRepository = walletRepository;
        this.affiliationClient = affiliationClient;
        this.clientExecutor = clientExecutor;
        this.walletMapper = walletMapper;
        this.properties = properties;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public BankAccountResponse getMyBankAccount(Jwt jwt) {
        UUID caregiverAccountId = PaymentActor.accountId(jwt);
        BankAccount account = bankAccountRepository
                .findByOwnerTypeAndOwnerId(WalletOwnerType.CAREGIVER, caregiverAccountId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "BANK_ACCOUNT_NOT_FOUND", "Bạn chưa liên kết tài khoản ngân hàng."));
        return walletMapper.toBankAccount(account);
    }

    @Override
    @Transactional
    public BankAccountResponse updateMyBankAccount(Jwt jwt, UpdateBankAccountRequest request) {
        if (!PaymentActor.hasStepUpVerification(jwt)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "STEP_UP_REQUIRED", "Vui lòng xác thực lại OTP trước khi đổi tài khoản.");
        }

        UUID caregiverAccountId = PaymentActor.accountId(jwt);
        UUID caregiverProfileId = clientExecutor.executeOptional(
                "caregiver-service",
                () -> affiliationClient.getCaregiverIdByAccountId(caregiverAccountId),
                "CAREGIVER_SERVICE_UNAVAILABLE",
                "Không thể xác minh thông tin nhân viên lúc này.");
        AffiliationContractResponse affiliation = caregiverProfileId == null
                ? null
                : clientExecutor.executeOptional(
                        "caregiver-service",
                        () -> affiliationClient.getAffiliation(caregiverProfileId),
                        "CAREGIVER_SERVICE_UNAVAILABLE",
                        "Không thể xác minh thông tin nhân viên lúc này.");
        String expectedName = (affiliation != null && affiliation.caregiverFullName() != null)
                ? affiliation.caregiverFullName()
                : PaymentActor.fullName(jwt);

        if (expectedName != null
                && !expectedName.isBlank()
                && !normalizeVietnameseName(expectedName).equals(normalizeVietnameseName(request.holderName()))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "NAME_MISMATCH",
                    "Tên chủ tài khoản phải trùng với họ tên trên CCCD đã xác minh.");
        }

        Instant now = Instant.now(clock);
        BankAccount account = bankAccountRepository
                .findByOwnerTypeAndOwnerId(WalletOwnerType.CAREGIVER, caregiverAccountId)
                .map(existing -> {
                    existing.updateDetails(
                            request.bankCode().trim().toUpperCase(Locale.ROOT),
                            request.accountNumber().trim(),
                            request.holderName().trim(),
                            true);
                    return existing;
                })
                .orElseGet(() -> new BankAccount(
                        UuidV7.next(now),
                        WalletOwnerType.CAREGIVER,
                        caregiverAccountId,
                        request.bankCode().trim().toUpperCase(Locale.ROOT),
                        request.accountNumber().trim(),
                        request.holderName().trim(),
                        true));
        BankAccount saved = bankAccountRepository.save(account);

        Wallet wallet = walletService.getOrCreateWallet(WalletOwnerType.CAREGIVER, caregiverAccountId);
        wallet.lockPayoutUntil(now.plus(properties.bankChangeLockHoursOrDefault(), ChronoUnit.HOURS));
        walletRepository.save(wallet);

        audit.record("BANK_ACCOUNT_UPDATED", "BankAccount", saved.getId(), null);
        return walletMapper.toBankAccount(saved);
    }

    static String normalizeVietnameseName(String raw) {
        String replaced = raw.trim().replace('đ', 'd').replace('Đ', 'D');
        String nfd = Normalizer.normalize(replaced, Normalizer.Form.NFD);
        return COMBINING_MARKS
                .matcher(nfd)
                .replaceAll("")
                .replaceAll("\\s+", " ")
                .toUpperCase(Locale.ROOT);
    }
}
