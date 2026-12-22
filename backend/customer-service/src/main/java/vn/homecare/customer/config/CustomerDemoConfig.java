package vn.homecare.customer.config;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import vn.homecare.common.security.EncryptedStringConverter;

/**
 * Idempotent demo customer & care-recipient seeder across elderly, hospital patient, and postpartum mother groups
 * using deterministic UUIDs aligned with identity-service, booking-service, care-record-service, and incident-service
 * (US-15-009, profile {@code demo} only; fake data).
 */
@Configuration
@Profile("demo")
public class CustomerDemoConfig {

    public static final UUID DEMO_CUSTOMER_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000001");
    public static final UUID DEMO_ELDER_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000002");
    public static final UUID DEMO_RECIPIENT_ELDERLY = UUID.fromString("22220000-0000-7000-8000-000000000001");
    public static final UUID DEMO_RECIPIENT_HOSPITAL = UUID.fromString("22220000-0000-7000-8000-000000000002");
    public static final UUID DEMO_RECIPIENT_MOTHER_BABY = UUID.fromString("22220000-0000-7000-8000-000000000003");

    @Bean
    ApplicationRunner seedCustomerDemoData(
            JdbcTemplate jdbcTemplate,
            EncryptedStringConverter encryptedStringConverter,
            TransactionTemplate txTemplate) {
        return args -> txTemplate.executeWithoutResult(status -> {
            Timestamp now = Timestamp.from(Instant.parse("2026-12-12T00:00:00Z"));
            String encryptedPhone = encryptedStringConverter.convertToDatabaseColumn("0900000001");

            jdbcTemplate.update(
                    """
                    INSERT INTO customer.customers (
                        id, account_id, full_name, phone_enc, preferred_language, created_at, updated_at, version
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, 0)
                    ON CONFLICT (account_id) DO NOTHING
                    """,
                    DEMO_CUSTOMER_ACCOUNT_ID,
                    DEMO_CUSTOMER_ACCOUNT_ID,
                    "Nguyễn Thị Khách (Demo)",
                    encryptedPhone,
                    "Tiếng Việt",
                    now,
                    now);

            UUID ownerCustomerId = jdbcTemplate.queryForObject(
                    "SELECT id FROM customer.customers WHERE account_id = ?", UUID.class, DEMO_CUSTOMER_ACCOUNT_ID);

            insertRecipient(
                    jdbcTemplate,
                    DEMO_RECIPIENT_ELDERLY,
                    ownerCustomerId,
                    "Bà Trần Thị Nội (Demo)",
                    LocalDate.of(1946, 4, 12),
                    "FEMALE",
                    "ME",
                    "ELDERLY",
                    "ASSISTED",
                    "ALERT",
                    "PARTIAL",
                    DEMO_ELDER_ACCOUNT_ID,
                    now);
            insertRecipient(
                    jdbcTemplate,
                    DEMO_RECIPIENT_HOSPITAL,
                    ownerCustomerId,
                    "Ông Lê Văn Bệnh (Demo)",
                    LocalDate.of(1955, 8, 20),
                    "MALE",
                    "BO",
                    "PATIENT",
                    "BEDRIDDEN",
                    "ALERT",
                    "FULL",
                    null,
                    now);
            insertRecipient(
                    jdbcTemplate,
                    DEMO_RECIPIENT_MOTHER_BABY,
                    ownerCustomerId,
                    "Chị Phạm Thị Mẹ & Bé (Demo)",
                    LocalDate.of(1996, 2, 15),
                    "FEMALE",
                    "VO",
                    "POSTPARTUM_MOTHER",
                    "SELF_SUFFICIENT",
                    "ALERT",
                    "PARTIAL",
                    null,
                    now);
        });
    }

    private static void insertRecipient(
            JdbcTemplate jdbcTemplate,
            UUID id,
            UUID ownerCustomerId,
            String fullName,
            LocalDate dob,
            String gender,
            String relationship,
            String recipientType,
            String mobilityLevel,
            String cognitiveStatus,
            String dependencyLevel,
            UUID elderAccountId,
            Timestamp now) {
        jdbcTemplate.update(
                """
                INSERT INTO customer.care_recipients (
                    id, owner_customer_id, full_name, date_of_birth, gender, relationship, recipient_type,
                    mobility_level, cognitive_status, dependency_level, lives_alone, elder_account_id,
                    created_at, updated_at, version
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, false, ?, ?, ?, 0)
                ON CONFLICT (id) DO NOTHING
                """,
                id,
                ownerCustomerId,
                fullName,
                Date.valueOf(dob),
                gender,
                relationship,
                recipientType,
                mobilityLevel,
                cognitiveStatus,
                dependencyLevel,
                elderAccountId,
                now,
                now);
    }
}
