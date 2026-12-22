package vn.homecare.payment.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.homecare.payment.repository.BankAccountRepository;
import vn.homecare.payment.repository.PaymentRepository;
import vn.homecare.payment.repository.PayoutRepository;

/**
 * Verifies US-15-009 {@code @Profile("demo")} Flyway migrations and PaymentDemoConfig against real PostgreSQL.
 */
@Testcontainers
@ActiveProfiles("demo")
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.schemas=payment",
            "spring.flyway.default-schema=payment",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration,filesystem:src/main/resources/db/demo",
            "KC_SECRET_PAYMENT_SERVICE=test-only",
            "homecare.outbox.poll-interval=PT1H",
            "homecare.payment.release-poll-delay=PT1H"
        })
class PaymentDemoIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private static final String TEST_ENC_KEY = generateAesKeyBase64();

    private static String generateAesKeyBase64() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("homecare.security.encryption-key", () -> TEST_ENC_KEY);
    }

    @Autowired
    PaymentRepository paymentRepository;

    @Autowired
    BankAccountRepository bankAccountRepository;

    @Autowired
    PayoutRepository payoutRepository;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    @DisplayName(
            "TC-US-15-009-PAYMENT: demo profile seeds wallets, reconciliation, settlement, payouts & encrypted bank account")
    void demoProfileSeedsPaymentDataSafely() {
        assertThat(paymentRepository.count()).isEqualTo(1);
        assertThat(bankAccountRepository.count()).isEqualTo(1);
        assertThat(payoutRepository.count()).isEqualTo(1);
        Integer wallets = jdbc.queryForObject("SELECT count(*) FROM payment.wallets", Integer.class);
        Integer exceptions =
                jdbc.queryForObject("SELECT count(*) FROM payment.reconciliation_exceptions", Integer.class);
        Integer settlements = jdbc.queryForObject("SELECT count(*) FROM payment.partner_settlements", Integer.class);
        assertThat(wallets).isEqualTo(2);
        assertThat(exceptions).isEqualTo(1);
        assertThat(settlements).isEqualTo(1);

        String encBank =
                jdbc.queryForObject("SELECT account_number_enc FROM payment.bank_accounts LIMIT 1", String.class);
        assertThat(encBank).startsWith("v2:");

        String partnerOrgId = jdbc.queryForObject(
                "SELECT partner_org_id::text FROM payment.partner_settlements LIMIT 1", String.class);
        assertThat(partnerOrgId).isEqualTo("0193f0a2-0000-7000-8000-00000000a001");
    }
}
