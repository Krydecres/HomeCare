package vn.homecare.booking.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.booking.client.CareContextView;
import vn.homecare.booking.client.CatalogPricingClient;
import vn.homecare.booking.client.CustomerContextClient;
import vn.homecare.booking.client.PolicyVersionView;
import vn.homecare.booking.client.PriceQuoteView;
import vn.homecare.booking.client.ServiceAreaView;
import vn.homecare.booking.client.ServiceRequirementView;

/**
 * End-to-end integration test for booking-service against real PostgreSQL (Flyway schema) + Redis (R-20, R-37).
 */
@Testcontainers
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.schemas=booking",
            "spring.flyway.default-schema=booking",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "KC_SECRET_BOOKING_SERVICE=test-only",
            "homecare.outbox.poll-interval=PT1H",
            "homecare.booking.expiry-poll-delay=PT1H",
            "homecare.booking.reminder-poll-delay=PT1H"
        })
@AutoConfigureMockMvc
class BookingIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"));

    @Container
    @ServiceConnection(name = "redis")
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);

    @DynamicPropertySource
    static void randomKeys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", BookingIntegrationTest::randomBase64Key);
        registry.add("homecare.security.lookup-hash-key", BookingIntegrationTest::randomBase64Key);
    }

    private static String randomBase64Key() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JsonMapper jsonMapper;

    @MockitoBean
    CatalogPricingClient catalogPricingClient;

    @MockitoBean
    CustomerContextClient customerContextClient;

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Test
    @DisplayName("TC-US-05-001-8: quote → tạo đơn → xem chi tiết → chặn trùng lịch & giữ chỗ Redis")
    void fullQuoteAndBookingLifecycleWithRealPostgresAndRedis() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();

        Instant start = Instant.now().plus(8, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        Instant end = start.plus(3, ChronoUnit.HOURS);

        when(customerContextClient.getCareContext(recipientId))
                .thenReturn(new CareContextView(
                        recipientId,
                        customerId,
                        customerId,
                        "Bà Nguyễn Thị Lan",
                        "ELDERLY",
                        "ASSISTED",
                        "ALERT",
                        "PARTIAL",
                        false,
                        false,
                        true,
                        false,
                        null,
                        List.of(),
                        "HOME",
                        "21550",
                        13.7589,
                        109.2185,
                        false,
                        null,
                        null,
                        null,
                        null,
                        null,
                        Map.of(),
                        List.of(new CareContextView.CareContextEmergencyContactView(
                                "Anh Phạm Minh Tuấn", "0912345678", "Con trai", (short) 1, true))));
        when(catalogPricingClient.getServiceArea("21550"))
                .thenReturn(new ServiceAreaView(
                        UUID.randomUUID(),
                        "21550",
                        "52",
                        "Gia Lai",
                        "Quy Nhơn Nam",
                        "ACTIVE",
                        13.75,
                        109.21,
                        5000,
                        null,
                        null,
                        null,
                        false,
                        0L));
        when(catalogPricingClient.getServiceRequirements(serviceId))
                .thenReturn(new ServiceRequirementView(
                        serviceId, "ELDERLY_DAILY_CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of()));
        when(catalogPricingClient.quote(any()))
                .thenReturn(new PriceQuoteView(
                        serviceId, "HOUR", 3, 1, 120_000L, 360_000L, 0L, List.of(), 0L, 10_000L, 370_000L, 1));
        when(catalogPricingClient.getActivePolicy(null))
                .thenReturn(new PolicyVersionView(
                        UUID.randomUUID(),
                        1,
                        Map.of("gt24hRefundPct", 100),
                        Map.of("C1", 2500),
                        500,
                        10_000L,
                        50_000L,
                        24,
                        Map.of(),
                        Instant.now(),
                        "ACTIVE",
                        "admin",
                        null,
                        Instant.now()));

        var customerToken = jwt().jwt(j -> j.subject("kc-user")
                        .claim("accountId", customerId.toString())
                        .claim("roles", List.of("CUSTOMER")))
                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));

        String quoteReq = """
                {
                  "careRecipientId": "%s",
                  "careServiceId": "%s",
                  "bookingType": "ONE_TIME",
                  "startAt": "%s",
                  "endAt": "%s",
                  "priceUnit": "HOUR"
                }
                """.formatted(recipientId, serviceId, start, end);

        MvcResult quoteRes = mvc.perform(post("/api/v1/quotes")
                        .with(customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quoteReq))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalVnd").value(370_000))
                .andReturn();

        JsonNode quoteNode = jsonMapper.readTree(quoteRes.getResponse().getContentAsString());
        String quoteId = quoteNode.get("quoteId").asString();

        String bookingReq = """
                {
                  "quoteId": "%s",
                  "selectedCaregiverId": "%s",
                  "notes": "Bà hơi lãng tai",
                  "acceptedCancellationPolicy": true
                }
                """.formatted(quoteId, caregiverId);

        MvcResult bookingRes = mvc.perform(post("/api/v1/bookings")
                        .with(customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingReq))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.shifts[0].holdExpiresAt").isNotEmpty())
                .andReturn();

        String bookingId = jsonMapper
                .readTree(bookingRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        mvc.perform(get("/api/v1/bookings/" + bookingId).with(customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes").value("Bà hơi lãng tai"))
                .andExpect(jsonPath("$.timeline[0].toStatus").value("PENDING_PAYMENT"));

        Integer outboxCount = jdbc.queryForObject(
                "SELECT count(*) FROM booking.outbox_events WHERE aggregate_id = ?::uuid AND event_type = 'booking.created'",
                Integer.class,
                bookingId);
        assertThat(outboxCount).isEqualTo(1);

        // Second quote for the same recipient + overlapping time must hit SLOT_CONFLICT
        MvcResult quote2Res = mvc.perform(post("/api/v1/quotes")
                        .with(customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quoteReq))
                .andExpect(status().isCreated())
                .andReturn();
        String quote2Id = jsonMapper
                .readTree(quote2Res.getResponse().getContentAsString())
                .get("quoteId")
                .asString();

        mvc.perform(post("/api/v1/bookings")
                        .with(customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quoteId\":\"" + quote2Id + "\",\"acceptedCancellationPolicy\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("SLOT_CONFLICT"));
    }
}
