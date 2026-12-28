package vn.homecare.payment.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.payment.client.AffiliationContractResponse;
import vn.homecare.payment.client.BookingAmountClient;
import vn.homecare.payment.client.BookingShiftView;
import vn.homecare.payment.client.CaregiverAffiliationClient;
import vn.homecare.payment.client.CatalogPolicyClient;
import vn.homecare.payment.client.MomoGatewayClient;
import vn.homecare.payment.client.PaymentClientExecutor;
import vn.homecare.payment.client.PolicyVersionView;
import vn.homecare.payment.client.VnpayGatewayClient;
import vn.homecare.payment.config.PaymentProperties;
import vn.homecare.payment.dto.request.CreateManualRefundRequest;
import vn.homecare.payment.dto.request.CreatePayoutRequest;
import vn.homecare.payment.dto.request.MomoIpnRequest;
import vn.homecare.payment.dto.request.UpdateBankAccountRequest;
import vn.homecare.payment.dto.request.VnpayIpnRequest;
import vn.homecare.payment.dto.response.BankAccountResponse;
import vn.homecare.payment.dto.response.LedgerPosting;
import vn.homecare.payment.dto.response.MomoIpnResponse;
import vn.homecare.payment.dto.response.PayoutBatchResponse;
import vn.homecare.payment.dto.response.RefundResponse;
import vn.homecare.payment.dto.response.VnpayIpnResponse;
import vn.homecare.payment.entity.BankAccount;
import vn.homecare.payment.entity.EarningLine;
import vn.homecare.payment.entity.Payment;
import vn.homecare.payment.entity.PaymentGatewayType;
import vn.homecare.payment.entity.PaymentPurpose;
import vn.homecare.payment.entity.PaymentStatus;
import vn.homecare.payment.entity.Payout;
import vn.homecare.payment.entity.PayoutBatch;
import vn.homecare.payment.entity.PayoutBatchStatus;
import vn.homecare.payment.entity.Refund;
import vn.homecare.payment.entity.RefundStatus;
import vn.homecare.payment.entity.RefundType;
import vn.homecare.payment.entity.Wallet;
import vn.homecare.payment.entity.WalletOwnerType;
import vn.homecare.payment.mapper.PaymentMapperImpl;
import vn.homecare.payment.mapper.PayoutMapperImpl;
import vn.homecare.payment.mapper.WalletMapperImpl;
import vn.homecare.payment.repository.BankAccountRepository;
import vn.homecare.payment.repository.EarningLineRepository;
import vn.homecare.payment.repository.LedgerEntryRepository;
import vn.homecare.payment.repository.PartnerSettlementRepository;
import vn.homecare.payment.repository.PaymentRepository;
import vn.homecare.payment.repository.PayoutBatchRepository;
import vn.homecare.payment.repository.PayoutRepository;
import vn.homecare.payment.repository.RefundRepository;
import vn.homecare.payment.repository.WalletRepository;
import vn.homecare.payment.service.InvoiceService;
import vn.homecare.payment.service.RevenueSplitService;
import vn.homecare.payment.service.TaxWithholdingService;

@ExtendWith(MockitoExtension.class)
class PaymentCoreServicesTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Mock
    PaymentRepository paymentRepository;

    @Mock
    WalletRepository walletRepository;

    @Mock
    LedgerEntryRepository ledgerRepository;

    @Mock
    EarningLineRepository earningLineRepository;

    @Mock
    BankAccountRepository bankAccountRepository;

    @Mock
    PayoutRepository payoutRepository;

    @Mock
    PayoutBatchRepository payoutBatchRepository;

    @Mock
    RefundRepository refundRepository;

    @Mock
    PartnerSettlementRepository settlementRepository;

    @Mock
    BookingAmountClient bookingAmountClient;

    @Mock
    CatalogPolicyClient catalogPolicyClient;

    @Mock
    CaregiverAffiliationClient affiliationClient;

    @Mock
    InvoiceService invoiceService;

    @Mock
    TaxWithholdingService taxWithholdingService;

    @Mock
    RevenueSplitService mockSplitService;

    @Mock
    OutboxEventRecorder outbox;

    @Mock
    AuditEventRecorder audit;

    Clock fixedClock;
    PaymentProperties props;
    VnpayGatewayClient vnpayGateway;
    MomoGatewayClient momoGateway;
    PaymentClientExecutor clientExecutor;
    LedgerServiceImpl ledgerService;
    WalletServiceImpl walletService;
    PaymentCallbackServiceImpl callbackService;
    RevenueSplitServiceImpl revenueSplitService;
    BankAccountServiceImpl bankAccountService;
    PayoutServiceImpl payoutService;
    PayoutBatchServiceImpl payoutBatchService;
    RefundServiceImpl refundService;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        props = new PaymentProperties(
                "HC_TMN",
                "unit-test-vnpay-secret",
                "https://sandbox.vnpayment.vn",
                "http://localhost:5173/vnpay",
                "",
                "HC_MOMO",
                "unit-access",
                "unit-momo-secret",
                "https://test-payment.momo.vn",
                "http://localhost:5173/momo",
                100_000L,
                2_000_000L,
                24,
                7,
                24,
                true,
                150,
                500,
                null);
        vnpayGateway = new VnpayGatewayClient(props);
        momoGateway = new MomoGatewayClient(props);
        clientExecutor = new PaymentClientExecutor((CircuitBreakerFactory<?, ?>) null);
        ledgerService = new LedgerServiceImpl(ledgerRepository, fixedClock);
        walletService = new WalletServiceImpl(walletRepository, new WalletMapperImpl(), fixedClock);
        callbackService = new PaymentCallbackServiceImpl(
                paymentRepository,
                walletRepository,
                vnpayGateway,
                momoGateway,
                ledgerService,
                walletService,
                invoiceService,
                props,
                outbox,
                audit,
                JsonMapper.builder().build(),
                fixedClock);
        revenueSplitService = new RevenueSplitServiceImpl(
                bookingAmountClient,
                catalogPolicyClient,
                affiliationClient,
                clientExecutor,
                earningLineRepository,
                walletService,
                walletRepository,
                settlementRepository,
                taxWithholdingService,
                ledgerService,
                props,
                fixedClock);
        bankAccountService = new BankAccountServiceImpl(
                bankAccountRepository,
                walletService,
                walletRepository,
                affiliationClient,
                clientExecutor,
                new WalletMapperImpl(),
                props,
                audit,
                fixedClock);
        payoutService = new PayoutServiceImpl(
                payoutRepository,
                walletService,
                walletRepository,
                bankAccountRepository,
                affiliationClient,
                clientExecutor,
                ledgerService,
                new PayoutMapperImpl(),
                props,
                audit,
                fixedClock);
        payoutBatchService = new PayoutBatchServiceImpl(
                payoutBatchRepository,
                payoutRepository,
                ledgerService,
                new PayoutMapperImpl(),
                props,
                outbox,
                audit,
                fixedClock);
        refundService = new RefundServiceImpl(
                refundRepository,
                paymentRepository,
                vnpayGateway,
                momoGateway,
                ledgerService,
                mockSplitService,
                new PaymentMapperImpl(),
                props,
                outbox,
                audit,
                fixedClock);
    }

    @Test
    void caregiverOfferEstimateSubtractsCommissionAndWithholdingWithoutCreatingEarnings() {
        UUID caregiverId = UUID.randomUUID();
        PolicyVersionView policy = mock(PolicyVersionView.class);
        when(policy.commissionBpsByLevel()).thenReturn(Map.of("C3", 2000));
        when(catalogPolicyClient.getActivePolicy()).thenReturn(policy);

        var estimate = revenueSplitService.estimate(200_000L, caregiverId);

        assertThat(estimate.grossVnd()).isEqualTo(200_000L);
        assertThat(estimate.commissionVnd()).isEqualTo(40_000L);
        assertThat(estimate.taxVnd()).isEqualTo(2_400L);
        assertThat(estimate.netVnd()).isEqualTo(157_600L);
        verify(earningLineRepository, never()).save(any());
    }

    @Test
    @DisplayName("US-10-001 (R-35): VNPay IPN kiểm tra HMAC-SHA512, lệch số tiền, idempotent và bút toán escrow")
    void vnpayIpnVerifiesSignatureAmountAndIdempotency() {
        UUID bookingId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        Payment pending = new Payment(
                UUID.randomUUID(),
                bookingId,
                customerId,
                PaymentGatewayType.VNPAY,
                "HCTEST01",
                500_000L,
                PaymentPurpose.BOOKING,
                null,
                null,
                "https://sandbox");
        when(paymentRepository.findByGatewayTxnRef("HCTEST01")).thenReturn(Optional.of(pending));
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, String> badSigParams = Map.of(
                "vnp_TxnRef", "HCTEST01",
                "vnp_Amount", "50000000",
                "vnp_ResponseCode", "00",
                "vnp_SecureHash", "tampered-hash");
        assertThat(callbackService
                        .handleVnpayIpn(VnpayIpnRequest.fromParams(badSigParams), "127.0.0.1")
                        .rspCode())
                .isEqualTo("97");

        Map<String, String> badAmount = new TreeMap<>(Map.of(
                "vnp_TmnCode", "HC_TMN",
                "vnp_TxnRef", "HCTEST01",
                "vnp_Amount", "10000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00"));
        badAmount.put("vnp_SecureHash", vnpayGateway.signParams(badAmount));
        assertThat(callbackService
                        .handleVnpayIpn(VnpayIpnRequest.fromParams(badAmount), "127.0.0.1")
                        .rspCode())
                .isEqualTo("04");

        Map<String, String> valid = new TreeMap<>(Map.of(
                "vnp_TmnCode", "HC_TMN",
                "vnp_TxnRef", "HCTEST01",
                "vnp_Amount", "50000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00"));
        valid.put("vnp_SecureHash", vnpayGateway.signParams(valid));

        VnpayIpnResponse ok = callbackService.handleVnpayIpn(VnpayIpnRequest.fromParams(valid), "127.0.0.1");
        assertThat(ok.rspCode()).isEqualTo("00");
        assertThat(pending.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
        verify(outbox).record(eq("Payment"), eq(pending.getId()), eq("payment.succeeded"), any());

        // Idempotent replay returns 02 without double posting
        assertThat(callbackService
                        .handleVnpayIpn(VnpayIpnRequest.fromParams(valid), "127.0.0.1")
                        .rspCode())
                .isEqualTo("02");
    }

    @Test
    @DisplayName("US-10-001 (R-35): MoMo IPN xác minh HMAC-SHA256")
    void momoIpnVerifiesHmacSha256() {
        Payment pending = new Payment(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                PaymentGatewayType.MOMO,
                "MOMOREF1",
                250_000L,
                PaymentPurpose.BOOKING,
                null,
                null,
                "https://momo");
        when(paymentRepository.findByGatewayTxnRef("MOMOREF1")).thenReturn(Optional.of(pending));
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        MomoIpnResponse bad = callbackService.handleMomoIpn(new MomoIpnRequest(
                "HC_MOMO",
                "MOMOREF1",
                "REQ1",
                250_000L,
                "info",
                "momo_wallet",
                "T1",
                0,
                "Success",
                "qr",
                1L,
                "",
                "bad"));
        assertThat(bad.resultCode()).isEqualTo(10);

        String raw =
                "accessKey=unit-access&amount=250000&message=Success&orderId=MOMOREF1&partnerCode=HC_MOMO&requestId=REQ1&resultCode=0&transId=T1";
        String sig = momoGateway.signRawData(raw);
        MomoIpnResponse ok = callbackService.handleMomoIpn(new MomoIpnRequest(
                "HC_MOMO", "MOMOREF1", "REQ1", 250_000L, "info", "momo_wallet", "T1", 0, "Success", "qr", 1L, "", sig));
        assertThat(ok.resultCode()).isZero();
        assertThat(pending.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
    }

    @Test
    @DisplayName("US-10-003 / US-10-015 (OQ-041): ca 500k chia 3 phần (NV/Bệnh viện/Nền tảng + thuế) cân Nợ == Có")
    void threeWayRevenueSplitBalancesDoubleEntryLedger() {
        UUID shiftId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        UUID caregiverAccountId = UUID.randomUUID();
        UUID partnerId = UUID.randomUUID();

        when(earningLineRepository.findByShiftId(shiftId)).thenReturn(List.of());
        when(bookingAmountClient.getShift(shiftId))
                .thenReturn(new BookingShiftView(
                        shiftId,
                        bookingId,
                        "BK-1",
                        "SH-1",
                        customerId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        NOW.minusSeconds(7200),
                        NOW,
                        "COMPLETED",
                        caregiverId,
                        caregiverAccountId,
                        null,
                        null,
                        500_000L,
                        50_000L,
                        2,
                        "GL-QNN",
                        "Nhà riêng"));
        when(catalogPolicyClient.getActivePolicy())
                .thenReturn(new PolicyVersionView(
                        UUID.randomUUID(),
                        2,
                        Map.of(),
                        Map.of("C3", 2000),
                        500,
                        10_000L,
                        100_000L,
                        24,
                        Map.of(),
                        NOW,
                        "ACTIVE",
                        "admin",
                        null,
                        NOW));
        when(affiliationClient.getAffiliation(caregiverId))
                .thenReturn(new AffiliationContractResponse(
                        caregiverId,
                        caregiverAccountId,
                        "Nguyen Van An",
                        "C3",
                        partnerId,
                        "BV Gia Lai",
                        500,
                        true,
                        false));

        Wallet caregiverWallet = new Wallet(UUID.randomUUID(), WalletOwnerType.CAREGIVER, caregiverAccountId);
        Wallet partnerWallet = new Wallet(UUID.randomUUID(), WalletOwnerType.PARTNER_ORG, partnerId);
        when(walletRepository.findByOwnerTypeAndOwnerId(WalletOwnerType.CAREGIVER, caregiverAccountId))
                .thenReturn(Optional.of(caregiverWallet));
        when(walletRepository.findByOwnerTypeAndOwnerId(WalletOwnerType.PARTNER_ORG, partnerId))
                .thenReturn(Optional.of(partnerWallet));
        when(settlementRepository.findByPartnerOrgIdAndPeriod(eq(partnerId), any()))
                .thenReturn(Optional.empty());
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        revenueSplitService.recordShiftCompletion(shiftId, NOW);

        // 500k: 100k commission; platform funds 50k incentive, so taxable caregiver income is 450k.
        verify(affiliationClient).getAffiliation(caregiverId);
        assertThat(caregiverWallet.getPendingVnd()).isEqualTo(443_250L);
        assertThat(partnerWallet.getPendingVnd()).isEqualTo(25_000L);
        ArgumentCaptor<EarningLine> lineCaptor = ArgumentCaptor.forClass(EarningLine.class);
        verify(earningLineRepository).save(lineCaptor.capture());
        assertThat(lineCaptor.getValue().getCaregiverId()).isEqualTo(caregiverAccountId);
        assertThat(lineCaptor.getValue().getPartnerOrgId()).isEqualTo(partnerId);
        assertThat(lineCaptor.getValue().getPartnerShareVnd()).isEqualTo(25_000L);
        assertThat(lineCaptor.getValue().getTaxVnd()).isEqualTo(6_750L);
        assertThat(lineCaptor.getValue().getNetVnd()).isEqualTo(443_250L);
        assertThat(lineCaptor.getValue().getIncentiveVnd()).isEqualTo(50_000L);

        ArgumentCaptor<vn.homecare.payment.entity.PartnerSettlement> settlementCaptor =
                ArgumentCaptor.forClass(vn.homecare.payment.entity.PartnerSettlement.class);
        verify(settlementRepository).save(settlementCaptor.capture());
        assertThat(settlementCaptor.getValue().getPartnerOrgId()).isEqualTo(partnerId);
        assertThat(settlementCaptor.getValue().getTotalShifts()).isEqualTo(1);
        assertThat(settlementCaptor.getValue().getShareVnd()).isEqualTo(25_000L);
    }

    @Test
    @DisplayName(
            "US-10-015: ca hoàn thành dùng caregiverId (mã hồ sơ) để tra bệnh viện và chia đúng tỷ lệ, không chia 0đ")
    void completedShiftUsesCaregiverProfileIdForHospitalShareAndAccountIdForWallet() {
        UUID shiftId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID caregiverProfileId = UUID.fromString("44440000-0000-7000-8000-000000000001");
        UUID caregiverAccountId = UUID.fromString("11110000-0000-7000-8000-000000000004");
        UUID partnerId = UUID.fromString("0193f0a2-0000-7000-8000-00000000a001");

        when(earningLineRepository.findByShiftId(shiftId)).thenReturn(List.of());
        when(bookingAmountClient.getShift(shiftId))
                .thenReturn(new BookingShiftView(
                        shiftId,
                        bookingId,
                        "BK-DEMO03",
                        "SH-DEMO03",
                        customerId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        NOW.minusSeconds(14_400),
                        NOW,
                        "COMPLETED",
                        caregiverProfileId,
                        caregiverAccountId,
                        null,
                        null,
                        800_000L,
                        1,
                        "GL-QNN",
                        "BV Đa khoa Tỉnh Gia Lai"));
        when(catalogPolicyClient.getActivePolicy())
                .thenReturn(new PolicyVersionView(
                        UUID.randomUUID(),
                        1,
                        Map.of(),
                        Map.of("C3", 2000),
                        500,
                        10_000L,
                        100_000L,
                        24,
                        Map.of(),
                        NOW,
                        "ACTIVE",
                        "system",
                        null,
                        NOW));
        when(affiliationClient.getAffiliation(caregiverProfileId))
                .thenReturn(new AffiliationContractResponse(
                        caregiverProfileId,
                        caregiverAccountId,
                        "Phạm Thị Điều Dưỡng (Demo)",
                        "C3",
                        partnerId,
                        "BV Đa khoa Tỉnh Gia Lai – Cơ sở Quy Nhơn",
                        700,
                        true,
                        false));

        Wallet caregiverWallet = new Wallet(UUID.randomUUID(), WalletOwnerType.CAREGIVER, caregiverAccountId);
        Wallet partnerWallet = new Wallet(UUID.randomUUID(), WalletOwnerType.PARTNER_ORG, partnerId);
        when(walletRepository.findByOwnerTypeAndOwnerId(WalletOwnerType.CAREGIVER, caregiverAccountId))
                .thenReturn(Optional.of(caregiverWallet));
        when(walletRepository.findByOwnerTypeAndOwnerId(WalletOwnerType.PARTNER_ORG, partnerId))
                .thenReturn(Optional.of(partnerWallet));
        when(settlementRepository.findByPartnerOrgIdAndPeriod(eq(partnerId), any()))
                .thenReturn(Optional.empty());
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        revenueSplitService.recordShiftCompletion(shiftId, NOW);

        // 800k: 20% commission = 160k -> 7% hospital = 56k, 13% platform = 104k; pre-tax 640k, 1.5% tax = 9.6k, net =
        // 630.4k
        assertThat(partnerWallet.getPendingVnd()).isEqualTo(56_000L);
        assertThat(caregiverWallet.getPendingVnd()).isEqualTo(630_400L);
        verify(affiliationClient).getAffiliation(caregiverProfileId);
        verify(taxWithholdingService).recordWithholding(caregiverAccountId, NOW, 640_000L, 9_600L);
    }

    @Test
    @DisplayName("US-10-003: phát hiện & chặn bút toán mất cân đối Nợ != Có")
    void ledgerRejectsImbalancedJournal() {
        assertThatThrownBy(() -> ledgerService.recordJournal(
                        "TEST",
                        UUID.randomUUID(),
                        "Broken",
                        List.of(
                                LedgerPosting.debit("ESCROW", 100_000L),
                                LedgerPosting.credit("CAREGIVER_PENDING", 90_000L))))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("LEDGER_IMBALANCED");
    }

    @Test
    @DisplayName("US-10-005 / US-10-006: đổi ngân hàng kiểm tra OTP + tên không dấu, khóa rút 24h & chặn rút < 100k")
    void bankAccountStepUpNameMatchAndPayoutGuards() {
        UUID cgAccountId = UUID.randomUUID();
        UUID cgProfileId = UUID.randomUUID();
        Jwt noOtpJwt = Jwt.withTokenValue("t1")
                .header("alg", "none")
                .subject("sub")
                .claim("accountId", cgAccountId.toString())
                .claim("roles", List.of("CAREGIVER"))
                .build();
        Jwt otpJwt = Jwt.withTokenValue("t2")
                .header("alg", "none")
                .subject("sub")
                .claim("accountId", cgAccountId.toString())
                .claim("roles", List.of("CAREGIVER"))
                .claim("otpVerified", true)
                .build();

        assertThatThrownBy(() -> bankAccountService.updateMyBankAccount(
                        noOtpJwt, new UpdateBankAccountRequest("VCB", "0123456789", "Nguyen Van An")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("STEP_UP_REQUIRED");

        when(affiliationClient.getCaregiverIdByAccountId(cgAccountId)).thenReturn(cgProfileId);
        when(affiliationClient.getAffiliation(cgProfileId))
                .thenReturn(new AffiliationContractResponse(
                        cgProfileId, cgAccountId, "Nguyễn Văn Ân", "C3", null, null, null, true, false));
        assertThatThrownBy(() -> bankAccountService.updateMyBankAccount(
                        otpJwt, new UpdateBankAccountRequest("VCB", "0123456789", "Tran Thi B")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("NAME_MISMATCH");

        Wallet wallet = new Wallet(UUID.randomUUID(), WalletOwnerType.CAREGIVER, cgAccountId);
        wallet.addAvailable(500_000L);
        when(bankAccountRepository.findByOwnerTypeAndOwnerId(WalletOwnerType.CAREGIVER, cgAccountId))
                .thenReturn(Optional.empty());
        when(bankAccountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(walletRepository.findByOwnerTypeAndOwnerId(WalletOwnerType.CAREGIVER, cgAccountId))
                .thenReturn(Optional.of(wallet));

        BankAccountResponse saved = bankAccountService.updateMyBankAccount(
                otpJwt, new UpdateBankAccountRequest("VCB", "0123456789", "NGUYEN VAN AN"));
        assertThat(saved.maskedAccountNumber()).isEqualTo("****6789");
        assertThat(wallet.isPayoutLocked(NOW)).isTrue();

        when(bankAccountRepository.findByOwnerTypeAndOwnerId(WalletOwnerType.CAREGIVER, cgAccountId))
                .thenReturn(Optional.of(new BankAccount(
                        UUID.randomUUID(),
                        WalletOwnerType.CAREGIVER,
                        cgAccountId,
                        "VCB",
                        "0123456789",
                        "NGUYEN VAN AN",
                        true)));
        assertThatThrownBy(() -> payoutService.requestPayout(otpJwt, new CreatePayoutRequest(150_000L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("PAYOUT_LOCKED");

        // Unlock and test minimum 100k guard
        wallet.lockPayoutUntil(NOW.minusSeconds(1));
        assertThatThrownBy(() -> payoutService.requestPayout(otpJwt, new CreatePayoutRequest(50_000L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("BELOW_MINIMUM");

        verify(affiliationClient, never()).getAffiliation(cgAccountId);
    }

    @Test
    @DisplayName(
            "US-10-005 / US-10-006: tra mã hồ sơ theo accountId để khóa rút tiền khi fraudSuspended và kiểm tên eKYC")
    void payoutAndBankAccountResolveProfileIdAndBlockFraudSuspendedPayout() {
        UUID cgAccountId = UUID.fromString("11110000-0000-7000-8000-000000000004");
        UUID cgProfileId = UUID.fromString("44440000-0000-7000-8000-000000000001");
        Jwt otpJwt = Jwt.withTokenValue("t-fraud")
                .header("alg", "none")
                .subject("sub-fraud")
                .claim("accountId", cgAccountId.toString())
                .claim("roles", List.of("CAREGIVER"))
                .claim("otpVerified", true)
                .build();

        when(affiliationClient.getCaregiverIdByAccountId(cgAccountId)).thenReturn(cgProfileId);
        when(affiliationClient.getAffiliation(cgProfileId))
                .thenReturn(new AffiliationContractResponse(
                        cgProfileId,
                        cgAccountId,
                        "Phạm Thị Điều Dưỡng",
                        "C3",
                        UUID.fromString("0193f0a2-0000-7000-8000-00000000a001"),
                        "BV Đa khoa Tỉnh Gia Lai",
                        500,
                        true,
                        true));

        assertThatThrownBy(() -> payoutService.requestPayout(otpJwt, new CreatePayoutRequest(200_000L)))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(be.getErrorCode()).isEqualTo("PAYOUT_FROZEN");
                });

        assertThatThrownBy(() -> bankAccountService.updateMyBankAccount(
                        otpJwt, new UpdateBankAccountRequest("VCB", "0123456789", "NGUYEN KHAC TEN")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("NAME_MISMATCH");

        verify(affiliationClient, never()).getAffiliation(cgAccountId);
    }

    @Test
    @DisplayName("US-10-006 / US-10-009 (R-35): duyệt 2 người độc lập cho lô chi & hoàn tiền > 2 triệu VND")
    void dualApprovalEnforcedForPayoutBatchAndManualRefund() {
        UUID creator = UUID.randomUUID();
        UUID approver1 = UUID.randomUUID();
        UUID approver2 = UUID.randomUUID();
        Jwt creatorJwt = jwt(creator, "ACCOUNTANT");
        Jwt approver1Jwt = jwt(approver1, "ACCOUNTANT");
        Jwt approver2Jwt = jwt(approver2, "ACCOUNTANT");

        UUID batchId = UUID.randomUUID();
        PayoutBatch largeBatch = new PayoutBatch(batchId, "PB-000001", 3_000_000L, 1, creator, "file.csv");
        when(payoutBatchRepository.findById(batchId)).thenReturn(Optional.of(largeBatch));

        assertThatThrownBy(() -> payoutBatchService.approveBatch(creatorJwt, batchId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("SAME_APPROVER");

        PayoutBatchResponse step1 = payoutBatchService.approveBatch(approver1Jwt, batchId);
        assertThat(step1.status()).isEqualTo(PayoutBatchStatus.PENDING_SECOND_APPROVAL.name());

        assertThatThrownBy(() -> payoutBatchService.approveBatch(approver1Jwt, batchId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("SAME_APPROVER");

        when(payoutRepository.findByBatchId(batchId))
                .thenReturn(List.of(new Payout(UUID.randomUUID(), UUID.randomUUID(), 3_000_000L, NOW)));
        PayoutBatchResponse step2 = payoutBatchService.approveBatch(approver2Jwt, batchId);
        assertThat(step2.status()).isEqualTo(PayoutBatchStatus.APPROVED.name());

        // Manual refund exceeding paid throws REFUND_EXCEEDS_PAID; > 2M requires second approver
        UUID paymentId = UUID.randomUUID();
        Payment paid = new Payment(
                paymentId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                PaymentGatewayType.VNPAY,
                "REF-HIGH",
                2_500_000L,
                PaymentPurpose.BOOKING,
                null,
                null,
                "url");
        paid.markSucceeded(NOW, "{}");
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(paid));

        assertThatThrownBy(() -> refundService.createManualRefund(
                        creatorJwt, new CreateManualRefundRequest(paymentId, 3_000_000L, "Hoàn lố")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("REFUND_EXCEEDS_PAID");

        UUID refundId = UUID.randomUUID();
        Refund manualRefund = new Refund(
                refundId,
                paymentId,
                paid.getBookingId(),
                2_200_000L,
                "Bồi hoàn đặc biệt",
                RefundType.MANUAL,
                RefundStatus.PENDING,
                creator);
        when(refundRepository.findById(refundId)).thenReturn(Optional.of(manualRefund));
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RefundResponse rfStep1 = refundService.approveManualRefund(approver1Jwt, refundId);
        assertThat(rfStep1.status()).isEqualTo("PENDING_SECOND_APPROVAL");
        RefundResponse rfStep2 = refundService.approveManualRefund(approver2Jwt, refundId);
        assertThat(rfStep2.status()).isEqualTo("SUCCEEDED");
        assertThat(paid.getStatus()).isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
    }

    @Test
    @DisplayName("SOA fault isolation: downstream timeout/5xx maps to 503 and optional 404 returns null safely")
    void faultIsolationMapsDownstreamErrors() {
        assertThatThrownBy(() -> clientExecutor.execute(
                        "booking-service",
                        () -> {
                            throw new ResourceAccessException("Connection timed out");
                        },
                        "BOOKING_NOT_FOUND",
                        "Not found",
                        "BOOKING_SERVICE_UNAVAILABLE",
                        "Service unavailable"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(be.getErrorCode()).isEqualTo("BOOKING_SERVICE_UNAVAILABLE");
                });

        Object missing = clientExecutor.executeOptional(
                "caregiver-service",
                () -> {
                    throw HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", null, null, null);
                },
                "CAREGIVER_SERVICE_UNAVAILABLE",
                "Caregiver unavailable");
        assertThat(missing).isNull();
    }

    private static Jwt jwt(UUID id, String role) {
        return Jwt.withTokenValue("tok-" + role)
                .header("alg", "none")
                .subject("sub-" + id)
                .claim("accountId", id.toString())
                .claim("roles", List.of(role))
                .build();
    }
}
