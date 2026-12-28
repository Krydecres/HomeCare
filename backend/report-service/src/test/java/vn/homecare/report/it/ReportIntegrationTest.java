package vn.homecare.report.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import vn.homecare.report.event.AuditEventListener;
import vn.homecare.report.event.DomainEventListener;

/**
 * Event → read model → API against real PostgreSQL with the Flyway schema (R-20). RabbitMQ is mocked: messages are
 * handed to the listeners directly, as the broker would.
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
            "homecare.outbox.poll-interval=PT1H"
        })
@AutoConfigureMockMvc
class ReportIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"));

    @DynamicPropertySource
    static void randomKeys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", ReportIntegrationTest::randomKey);
        registry.add("homecare.security.lookup-hash-key", ReportIntegrationTest::randomKey);
    }

    private static String randomKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Autowired
    AuditEventListener auditEventListener;

    @Autowired
    DomainEventListener domainEventListener;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MockMvc mvc;

    private static Message message(UUID eventId, String type, String payload) {
        String body = """
                {"eventId":"%s","eventType":"%s","occurredAt":"%s","producer":"test-service",
                 "correlationId":"corr-abcdef12","version":1,"payload":%s}
                """.formatted(eventId, type, Instant.now(), payload);
        return new Message(body.getBytes(StandardCharsets.UTF_8), new MessageProperties());
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    @DisplayName("TC-US-13-004-5: audit log append-only – UPDATE/DELETE bị DB chặn; trùng event chỉ lưu 1 lần")
    void auditLogIsAppendOnly() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID resource = UUID.randomUUID();
        Message m = message(
                eventId,
                "audit.recorded",
                "{\"actorId\":\"system\",\"actorRoles\":[],\"action\":\"ACCOUNT_LOCKED\",\"resourceType\":\"Account\","
                        + "\"resourceId\":\"" + resource + "\"}");
        auditEventListener.onAuditRecorded(m);
        auditEventListener.onAuditRecorded(m);

        assertThat(jdbc.queryForObject(
                        "SELECT count(*) FROM report.audit_logs WHERE event_id = ?", Long.class, eventId))
                .isEqualTo(1);
        assertThatThrownBy(() -> jdbc.update("DELETE FROM report.audit_logs")).hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbc.update("UPDATE report.audit_logs SET action = 'X'"))
                .hasMessageContaining("append-only");

        mvc.perform(get("/api/v1/admin/audit-logs")
                        .param("resourceId", resource.toString())
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].action").value("ACCOUNT_LOCKED"));
    }

    @Test
    @DisplayName("TC-US-13-001-4 / TC-US-13-002-3: event nghiệp vụ → dashboard và báo cáo thiếu hụt (upsert cộng dồn)")
    void eventsFeedDashboardAndGaps() throws Exception {
        String ward = "IT" + (int) (Math.random() * 1000);
        for (int i = 0; i < 4; i++) {
            domainEventListener.onEvent(message(
                    UUID.randomUUID(),
                    "booking.created",
                    "{\"wardCode\":\"" + ward + "\",\"startTime\":\"" + Instant.now() + "\"}"));
        }
        UUID noMatch = UUID.randomUUID();
        Message unfilled = message(
                noMatch,
                "dispatch.no-match",
                "{\"wardCode\":\"" + ward + "\",\"startTime\":\"" + Instant.now() + "\"}");
        domainEventListener.onEvent(unfilled);
        domainEventListener.onEvent(unfilled); // redelivery: counted once
        UUID caregiver = UUID.randomUUID();
        domainEventListener.onEvent(message(
                UUID.randomUUID(),
                "caregiver.verified",
                "{\"caregiverId\":\"" + caregiver + "\",\"wardCode\":\"" + ward + "\",\"level\":\"C2\"}"));
        domainEventListener.onEvent(
                message(UUID.randomUUID(), "shift.completed", "{\"caregiverId\":\"" + caregiver + "\"}"));

        mvc.perform(get("/api/v1/admin/dashboard").param("wardCode", ward).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingsCreated").value(4))
                .andExpect(jsonPath("$.shiftsUnfilled").value(1))
                .andExpect(jsonPath("$.fillRate").value(0.75))
                .andExpect(jsonPath("$.activeCaregivers").value(1));
        mvc.perform(get("/api/v1/admin/reports/staffing-gaps")
                        .param("wardCode", ward)
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heatmap[0].requestedShifts").value(4))
                .andExpect(jsonPath("$.heatmap[0].unfilledShifts").value(1))
                .andExpect(jsonPath("$.suggestions[0].code").value("RAISE_HARD_SHIFT_BONUS"));
        mvc.perform(get("/api/v1/admin/reports/caregiver-performance")
                        .param("wardCode", ward)
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].completedShifts").value(1))
                .andExpect(jsonPath("$.content[0].level").value("C2"));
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
        java.nio.file.Path out = java.nio.file.Path.of("target", "openapi", "report-service.json");
        java.nio.file.Files.createDirectories(out.getParent());
        java.nio.file.Files.writeString(out, spec);
    }
}
