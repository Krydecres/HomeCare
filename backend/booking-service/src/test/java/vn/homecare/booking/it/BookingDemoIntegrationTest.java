package vn.homecare.booking.it;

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
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import vn.homecare.booking.config.BookingDemoConfig;
import vn.homecare.booking.repository.BookingRepository;

/**
 * Verifies US-15-009 {@code @Profile("demo")} Flyway migrations and demo data initialization against real PostgreSQL.
 */
@Testcontainers
@ActiveProfiles("demo")
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.schemas=booking",
            "spring.flyway.default-schema=booking",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration,filesystem:src/main/resources/db/demo",
            "KC_SECRET_BOOKING_SERVICE=test-only",
            "homecare.outbox.poll-interval=PT1H",
            "homecare.booking.expiry-poll-delay=PT1H",
            "homecare.booking.reminder-poll-delay=PT1H"
        })
class BookingDemoIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);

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
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("homecare.security.encryption-key", () -> TEST_ENC_KEY);
    }

    @Autowired
    BookingRepository bookingRepository;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    @DisplayName(
            "TC-US-15-009-BOOKING: demo profile seeds all 7 booking statuses, quotes/waitlist SQL, with v2 encryption")
    void demoProfileSeedsAllBookingStatusesSafely() {
        assertThat(bookingRepository.count()).isEqualTo(7);
        Integer quoteCount = jdbc.queryForObject("SELECT count(*) FROM booking.quotes", Integer.class);
        Integer waitlistCount = jdbc.queryForObject("SELECT count(*) FROM booking.waitlist_entries", Integer.class);
        assertThat(quoteCount).isEqualTo(1);
        assertThat(waitlistCount).isEqualTo(1);

        String encLoc = jdbc.queryForObject(
                "SELECT location_snapshot_enc FROM booking.bookings WHERE id = ?",
                String.class,
                BookingDemoConfig.DEMO_CONFIRMED_BOOKING_ID);
        assertThat(encLoc).startsWith("v2:");

        String wardCode = jdbc.queryForObject(
                "SELECT ward_code FROM booking.bookings WHERE id = ?",
                String.class,
                BookingDemoConfig.DEMO_CONFIRMED_BOOKING_ID);
        assertThat(wardCode).isEqualTo(BookingDemoConfig.DEMO_WARD_CODE);

        String serviceId = jdbc.queryForObject(
                "SELECT care_service_id::text FROM booking.bookings WHERE id = ?",
                String.class,
                BookingDemoConfig.DEMO_CONFIRMED_BOOKING_ID);
        assertThat(serviceId).isEqualTo(BookingDemoConfig.DEMO_SERVICE_HOSPITAL.toString());
    }
}
