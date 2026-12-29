package vn.homecare.notification.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import vn.homecare.common.security.WsTicketCodec;
import vn.homecare.common.storage.FileStorageService;
import vn.homecare.notification.client.AccountContactView;
import vn.homecare.notification.client.CareContextClient;
import vn.homecare.notification.client.CareContextView;
import vn.homecare.notification.client.IdentityAccountClient;
import vn.homecare.notification.client.SmsSender;
import vn.homecare.notification.event.NotificationEventListener;
import vn.homecare.notification.service.DeliveryService;
import vn.homecare.notification.service.WsTicketService;

/**
 * Event → notification center / chat / SOS fan-out / broadcast against real PostgreSQL with the Flyway schema (R-20).
 * RabbitMQ, identity-service, customer-service, S3 and the SMS gateway are mocked.
 */
@Testcontainers
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "homecare.outbox.poll-interval=PT1H",
            "homecare.notification.jobs.retry-delay=PT1H",
            "homecare.notification.jobs.broadcast-delay=PT1H",
            "KC_SECRET_NOTIFICATION_SERVICE=test-only"
        })
@AutoConfigureMockMvc
class NotificationIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"));

    private static final String WS_SECRET = randomKey();

    @DynamicPropertySource
    static void keys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", NotificationIntegrationTest::randomKey);
        registry.add("homecare.security.lookup-hash-key", NotificationIntegrationTest::randomKey);
        registry.add("homecare.security.ws-ticket-secret", () -> WS_SECRET);
    }

    private static String randomKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    IdentityAccountClient identity;

    @MockitoBean
    CareContextClient careContext;

    @MockitoBean
    SmsSender smsSender;

    @MockitoBean
    FileStorageService storage;

    @Autowired
    NotificationEventListener listener;

    @Autowired
    DeliveryService deliveryService;

    @Autowired
    WsTicketService wsTicketService;

    @Autowired
    WsTicketCodec wsTicketCodec;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MockMvc mvc;

    @Test
    void caregiverCancellationAlertsCustomerWithoutPrivateReason() {
        UUID customer = UUID.randomUUID();
        event("shift.caregiver-cancelled", """
                {"customerAccountId":"%s","bookingId":"%s","shiftId":"%s","startAt":"2030-01-10T03:00:00Z","reason":"private reason"}
                """.formatted(customer, UUID.randomUUID(), UUID.randomUUID()));
        assertThat(jdbc.queryForObject(
                        "SELECT body FROM notification.notifications WHERE account_id = ? AND notification_type = 'REPLACEMENT_SEARCH_STARTED'",
                        String.class,
                        customer))
                .contains("đang tìm")
                .doesNotContain("private reason");
    }

    @Test
    void recurringBackupAndPrimaryDepartureNotifyOnlyBookingCustomer() {
        UUID customer = UUID.randomUUID();
        UUID booking = UUID.randomUUID();
        event("dispatch.recurring-backup-proposed", """
                {"customerAccountId":"%s","bookingId":"%s","backupCaregiverId":"%s"}
                """.formatted(customer, booking, UUID.randomUUID()));
        event("dispatch.recurring-primary-left", """
                {"customerAccountId":"%s","bookingId":"%s","affectedShiftCount":2}
                """.formatted(customer, booking));
        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM notification.notifications WHERE account_id = ? AND notification_type IN ('RECURRING_BACKUP_PROPOSED', 'RECURRING_PRIMARY_LEFT')",
                        Integer.class,
                        customer))
                .isEqualTo(2);
    }

    private void event(String type, String payload) {
        String body = """
                {"eventId":"%s","eventType":"%s","occurredAt":"%s","producer":"test","correlationId":null,
                 "version":1,"payload":%s}
                """.formatted(UUID.randomUUID(), type, Instant.now(), payload);
        listener.onEvent(new Message(body.getBytes(StandardCharsets.UTF_8), new MessageProperties()));
    }

    @Test
    void manualEscalationNotifiesDispatchersAndPartnerApprovers() throws Exception {
        UUID dispatcher = UUID.randomUUID();
        UUID partner = UUID.randomUUID();
        event("account.registered", """
                {"accountId":"%s","roles":["DISPATCHER"]}
                """.formatted(dispatcher));
        event("dispatch.manual-escalated", """
                {"shiftId":"%s","partnerAccountIds":["%s"]}
                """.formatted(UUID.randomUUID(), partner));

        mvc.perform(get("/api/v1/notifications").with(as(dispatcher, "DISPATCHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("MANUAL_DISPATCH"))
                .andExpect(jsonPath("$.content[0].deepLink").value("/dispatch"));
        mvc.perform(get("/api/v1/notifications").with(as(partner, "PARTNER_ORG")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("MANUAL_DISPATCH"))
                .andExpect(jsonPath("$.content[0].deepLink").value("/partner"));
    }

    @Test
    @DisplayName("US-03-006: giấy tờ sắp hết hạn nhắc đúng tài khoản mà không lộ loại giấy tờ")
    void documentRenewalReminder() throws Exception {
        UUID caregiverAccount = UUID.randomUUID();
        event("caregiver.license-expiring", """
                {"caregiverId":"%s","caregiverAccountId":"%s","documentType":"HEALTH_CERTIFICATE","daysRemaining":30}
                """.formatted(UUID.randomUUID(), caregiverAccount));
        mvc.perform(get("/api/v1/notifications").with(as(caregiverAccount, "CAREGIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("DOCUMENT_RENEWAL_DUE"))
                .andExpect(jsonPath("$.content[0].body").value(org.hamcrest.Matchers.containsString("30 ngày")))
                .andExpect(jsonPath("$.content[0].body")
                        .value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("HEALTH_CERTIFICATE"))));
    }

    private static RequestPostProcessor as(UUID accountId, String... roles) {
        return jwt().jwt(j -> j.claim("accountId", accountId.toString()))
                .authorities(java.util.Arrays.stream(roles)
                        .map(r -> (org.springframework.security.core.GrantedAuthority)
                                new SimpleGrantedAuthority("ROLE_" + r))
                        .toList());
    }

    @Test
    @DisplayName(
            "TC-US-11-003-5: dispatch.assigned mở chat; tin nhắn bị che SĐT; người ngoài ca 403; báo tin mới cho bên kia")
    void chatFlow() throws Exception {
        UUID shift = UUID.randomUUID();
        UUID customer = UUID.randomUUID();
        UUID caregiver = UUID.randomUUID();
        Instant start = Instant.now().plus(Duration.ofHours(1));
        event("dispatch.assigned", """
                {"shiftId":"%s","bookingId":"%s","customerAccountId":"%s","caregiverAccountId":"%s",
                 "startTime":"%s","endTime":"%s"}
                """.formatted(
                        shift, UUID.randomUUID(), customer, caregiver, start, start.plus(Duration.ofHours(4))));

        mvc.perform(post("/api/v1/conversations/" + shift + "/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Gọi em 0912345678 nhé\"}")
                        .with(as(customer, "CUSTOMER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("Gọi em [đã ẩn] nhé"))
                .andExpect(jsonPath("$.masked").value(true));
        mvc.perform(get("/api/v1/conversations/" + shift + "/messages").with(as(UUID.randomUUID(), "CUSTOMER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("NOT_PARTICIPANT"));
        mvc.perform(get("/api/v1/conversations/" + shift).with(as(caregiver, "CAREGIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(true))
                .andExpect(jsonPath("$.canCall").value(true));
        mvc.perform(post("/api/v1/masked-calls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shiftId\":\"" + shift + "\"}")
                        .with(as(caregiver, "CAREGIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.extension").isNotEmpty());
        // Encrypted at rest.
        String stored = jdbc.queryForObject(
                "SELECT content_enc FROM notification.messages m JOIN notification.conversations c "
                        + "ON c.id = m.conversation_id WHERE c.shift_id = ?",
                String.class,
                shift);
        assertThat(stored).doesNotContain("đã ẩn");
        // Both matched + the caregiver got NEW_MESSAGE.
        mvc.perform(get("/api/v1/notifications").with(as(caregiver, "CAREGIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2));

        event("shift.completed", "{\"shiftId\":\"" + shift + "\",\"completedAt\":\"2020-01-01T00:00:00Z\"}");
        mvc.perform(post("/api/v1/conversations/" + shift + "/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"còn đó không\"}")
                        .with(as(customer, "CUSTOMER")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONVERSATION_CLOSED"));
    }

    @Test
    @DisplayName(
            "TC-US-11-007-2 / TC-US-11-006-1: SOS gửi push + SMS + email song song, điều phối viên nhận, liên hệ khẩn cấp nhận SMS có link 1 lần")
    void sosFanOut() throws Exception {
        UUID dispatcher = UUID.randomUUID();
        UUID customer = UUID.randomUUID();
        UUID careRecipient = UUID.randomUUID();
        event(
                "account.roles-changed",
                "{\"accountId\":\"" + dispatcher + "\",\"role\":\"DISPATCHER\",\"granted\":true}");
        when(identity.webPushSubscriptions(any())).thenReturn(List.of());
        when(identity.contact(any())).thenReturn(new AccountContactView(customer, "Lan", null, "0912345678", "vi"));
        when(careContext.careContext(careRecipient))
                .thenReturn(new CareContextView(
                        careRecipient,
                        true,
                        List.of(new CareContextView.EmergencyContactView("Con", "0987654321", "CHILD"))));

        event("incident.sos-raised", """
                {"incidentId":"%s","customerAccountId":"%s","careRecipientId":"%s","priority":"P1"}
                """.formatted(UUID.randomUUID(), customer, careRecipient));

        Integer channels = jdbc.queryForObject(
                "SELECT count(DISTINCT d.channel) FROM notification.delivery_attempts d "
                        + "JOIN notification.notifications n ON n.id = d.notification_id "
                        + "WHERE n.account_id = ? AND n.notification_type = 'SOS'",
                Integer.class,
                customer);
        assertThat(channels).isEqualTo(4); // WEBSOCKET, WEB_PUSH, SMS, EMAIL
        mvc.perform(get("/api/v1/notifications/unread-count").with(as(dispatcher, "DISPATCHER")))
                .andExpect(jsonPath("$.unread").value(1));
        verify(smsSender, atLeastOnce()).send(eq("0912345678"), anyString());
        var smsText = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(smsSender).send(eq("0987654321"), smsText.capture());
        String token = smsText.getValue().replaceAll(".*/e/([A-Za-z0-9_-]+).*", "$1");
        mvc.perform(get("/api/v1/emergency-links/" + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reason").value("SOS"));
        mvc.perform(get("/api/v1/emergency-links/" + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("EMERGENCY_LINK_INVALID"));
        assertThat(deliveryService.deliverDue()).isGreaterThanOrEqualTo(0);
    }

    @Test
    @DisplayName("TC-US-11-001-4: tắt loại thường thì không nhận; trùng event chỉ 1 thông báo; đánh dấu đã đọc")
    void preferencesAndIdempotency() throws Exception {
        UUID customer = UUID.randomUUID();
        mvc.perform(put("/api/v1/notification-preferences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preferences\":{\"BOOKING_CREATED\":false}}")
                        .with(as(customer, "CUSTOMER")))
                .andExpect(status().isOk());
        event(
                "booking.created",
                "{\"customerAccountId\":\"" + customer + "\",\"bookingId\":\"" + UUID.randomUUID() + "\"}");
        String paid = "{\"customerAccountId\":\"" + customer + "\",\"amount\":350000}";
        String body = """
                {"eventId":"%s","eventType":"payment.succeeded","occurredAt":"%s","producer":"t","version":1,"payload":%s}
                """.formatted(UUID.randomUUID(), Instant.now(), paid);
        Message duplicate = new Message(body.getBytes(StandardCharsets.UTF_8), new MessageProperties());
        listener.onEvent(duplicate);
        listener.onEvent(duplicate);

        mvc.perform(get("/api/v1/notifications").with(as(customer, "CUSTOMER")))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("PAYMENT_SUCCEEDED"))
                .andExpect(jsonPath("$.content[0].body").value("Đã nhận thanh toán 350.000 ₫."));
        mvc.perform(post("/api/v1/notifications/read-all").with(as(customer, "CUSTOMER")))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/notifications/unread-count").with(as(customer, "CUSTOMER")))
                .andExpect(jsonPath("$.unread").value(0));
    }

    @Test
    @DisplayName(
            "TC-US-13-007-2 / TC-US-11-005-3: broadcast xem trước số người nhận rồi gửi; mẫu lưu thành version mới")
    void broadcastAndTemplates() throws Exception {
        UUID admin = UUID.randomUUID();
        UUID caregiver = UUID.randomUUID();
        event("caregiver.verified", "{\"caregiverAccountId\":\"" + caregiver + "\",\"wardCode\":\"BCT\"}");
        String request = "{\"title\":\"Tuyển ca đêm\",\"body\":\"Thưởng thêm 20%\",\"roles\":[\"CAREGIVER\"],"
                + "\"wardCodes\":[\"BCT\"]";
        mvc.perform(post("/api/v1/admin/broadcasts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request + ",\"previewOnly\":true}")
                        .with(as(admin, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipientCount").value(1))
                .andExpect(jsonPath("$.id").doesNotExist());
        mvc.perform(post("/api/v1/admin/broadcasts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request + "}")
                        .with(as(admin, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"))
                .andExpect(jsonPath("$.sentCount").value(1));
        mvc.perform(get("/api/v1/notifications").with(as(caregiver, "CAREGIVER")))
                .andExpect(jsonPath("$.content[?(@.type=='BROADCAST')].title").value("Tuyển ca đêm"));

        String template = "{\"channel\":\"SMS\",\"language\":\"vi\",\"titleTemplate\":\"SOS\","
                + "\"bodyTemplate\":\"Khẩn cấp tại {{place}}\",\"sampleVariables\":{\"place\":\"Quy Nhơn\"}";
        mvc.perform(put("/api/v1/admin/notification-templates/SOS")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(template + ",\"previewOnly\":true}")
                        .with(as(admin, "ADMIN")))
                .andExpect(jsonPath("$.previewBody").value("Khẩn cấp tại Quy Nhơn"))
                .andExpect(jsonPath("$.templateVersion").value(0));
        mvc.perform(put("/api/v1/admin/notification-templates/SOS")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(template + "}")
                        .with(as(admin, "ADMIN")))
                .andExpect(jsonPath("$.templateVersion").value(2));
    }

    @Test
    @DisplayName("TC-US-15-003-12: vé WebSocket chỉ dùng được 1 lần")
    void wsTicketIsOneTime() {
        String ticket = wsTicketCodec.issue(UUID.randomUUID().toString(), List.of("CUSTOMER"), Duration.ofSeconds(60));

        assertThat(wsTicketService.authenticate(ticket).roles()).containsExactly("CUSTOMER");
        assertThatThrownBy(() -> wsTicketService.authenticate(ticket)).hasMessageContaining("already used");
    }

    @Test
    @DisplayName("Xuất OpenAPI của service cho web (scripts/gen-api-types.py → frontend/src/shared/api/schema.d.ts)")
    void exportsOpenApi() throws Exception {
        String spec = mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/v3/api-docs")
                                .with(org.springframework.security.test.web.servlet.request
                                        .SecurityMockMvcRequestPostProcessors.jwt()))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                        .isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        java.nio.file.Path out = java.nio.file.Path.of("target", "openapi", "notification-service.json");
        java.nio.file.Files.createDirectories(out.getParent());
        java.nio.file.Files.writeString(out, spec);
    }
}
