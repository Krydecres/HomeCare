package vn.homecare.payment.config;

import java.time.Instant;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.support.TransactionTemplate;
import vn.homecare.payment.entity.BankAccount;
import vn.homecare.payment.entity.Payment;
import vn.homecare.payment.entity.PaymentGatewayType;
import vn.homecare.payment.entity.PaymentPurpose;
import vn.homecare.payment.entity.Payout;
import vn.homecare.payment.entity.WalletOwnerType;
import vn.homecare.payment.repository.BankAccountRepository;
import vn.homecare.payment.repository.PaymentRepository;
import vn.homecare.payment.repository.PayoutRepository;

/**
 * Idempotent demo data seeder encrypting bank account columns with runtime key and populating sample payment / payout
 * requests (US-15-009, profile {@code demo} only; fake data, no real PII).
 */
@Configuration
@Profile("demo")
public class PaymentDemoConfig {

    private static final UUID DEMO_CUSTOMER_ID = UUID.fromString("11110000-0000-7000-8000-000000000001");
    private static final UUID DEMO_CAREGIVER_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000004");
    private static final UUID DEMO_BOOKING_ID = UUID.fromString("66660000-0000-7000-8000-000000000003");
    private static final UUID DEMO_SHIFT_ID = UUID.fromString("77770000-0000-7000-8000-000000000003");
    private static final UUID DEMO_WALLET_ID = UUID.fromString("88880000-0000-7000-8000-000000000001");
    private static final UUID DEMO_PAYMENT_ID = UUID.fromString("cccc0000-0000-7000-8000-000000000001");
    private static final UUID DEMO_BANK_ACCOUNT_ID = UUID.fromString("dddd0000-0000-7000-8000-000000000001");
    private static final UUID DEMO_PAYOUT_ID = UUID.fromString("eeee0000-0000-7000-8000-000000000001");

    @Bean
    ApplicationRunner seedPaymentDemoData(
            PaymentRepository paymentRepository,
            BankAccountRepository bankAccountRepository,
            PayoutRepository payoutRepository,
            TransactionTemplate txTemplate) {
        return args -> txTemplate.executeWithoutResult(status -> {
            if (paymentRepository.findById(DEMO_PAYMENT_ID).isEmpty()) {
                Payment payment = new Payment(
                        DEMO_PAYMENT_ID,
                        DEMO_BOOKING_ID,
                        DEMO_CUSTOMER_ID,
                        PaymentGatewayType.VNPAY,
                        "HCDEMO0001",
                        810_000L,
                        PaymentPurpose.BOOKING,
                        DEMO_CAREGIVER_ACCOUNT_ID,
                        DEMO_SHIFT_ID,
                        "https://sandbox.vnpayment.vn/demo");
                payment.markSucceeded(Instant.parse("2026-12-10T02:05:00Z"), "{\"RspCode\":\"00\",\"demo\":true}");
                paymentRepository.save(payment);
            }

            if (bankAccountRepository
                    .findByOwnerTypeAndOwnerId(WalletOwnerType.CAREGIVER, DEMO_CAREGIVER_ACCOUNT_ID)
                    .isEmpty()) {
                bankAccountRepository.save(new BankAccount(
                        DEMO_BANK_ACCOUNT_ID,
                        WalletOwnerType.CAREGIVER,
                        DEMO_CAREGIVER_ACCOUNT_ID,
                        "VCB",
                        "0123456789",
                        "NGUYEN VAN DEMO",
                        true));
            }

            if (payoutRepository.findById(DEMO_PAYOUT_ID).isEmpty()) {
                payoutRepository.save(
                        new Payout(DEMO_PAYOUT_ID, DEMO_WALLET_ID, 500_000L, Instant.parse("2026-12-11T07:00:00Z")));
            }
        });
    }
}
