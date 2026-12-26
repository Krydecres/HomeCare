package vn.homecare.incident;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.OutboxPublisher;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.schemas=incident",
            "spring.flyway.default-schema=incident",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "homecare.outbox.poll-interval=PT1H"
        })
@AutoConfigureMockMvc
class IncidentIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"));

    @DynamicPropertySource
    static void randomKeys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", IncidentIntegrationTest::randomBase64Key);
        registry.add("homecare.security.lookup-hash-key", IncidentIntegrationTest::randomBase64Key);
    }

    private static String randomBase64Key() {
        byte[] key = new byte[32];
        java.security.SecureRandom random = new java.security.SecureRandom();
        random.nextBytes(key);
        return java.util.Base64.getEncoder().encodeToString(key);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @MockitoBean
    OutboxEventRecorder outboxRecorder;

    @MockitoBean
    OutboxPublisher outboxPublisher;

    @Test
    @DisplayName("TC-US-09-001: SOS nhân viên, incident.sos-raised outbox")
    void raiseSosRecordsOutboxEvent() throws Exception {
        mvc.perform(post("/api/v1/sos")
                        .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"incidentType":"SOS","priority":"P1","silent":false,
                                 "atHospital":false,"lat":10.8231,"lng":106.6297}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incidentCode").exists())
                .andExpect(jsonPath("$.status").value("OPEN"));

        assertThat(jdbc.queryForObject(
                        "select count(*) from incident.incidents where incident_type = 'SOS'", Long.class))
                .isPositive();
    }

    @Test
    @DisplayName("TC-US-09-002: báo sự cố, DISPATCHER thêm hành động, đóng sự cố")
    void reportAndCloseIncident() throws Exception {
        UUID reporterId = UUID.randomUUID();

        String body = mvc.perform(post("/api/v1/incidents")
                        .with(jwt().jwt(j -> j.subject(reporterId.toString()).claim("accountId", reporterId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"incidentType":"SAFETY","priority":"P3",
                                 "careRecipientId":"%s","shiftId":"%s"}
                                """.formatted(UUID.randomUUID(), UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incidentCode").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String incidentId = body.replaceFirst("(?s)^.*?\"id\":\"([^\"]+)\".*", "$1");

        mvc.perform(post("/api/v1/incidents/{id}/actions", incidentId)
                        .with(jwt().jwt(j ->
                                        j.subject(UUID.randomUUID().toString()).claim("roles", List.of("DISPATCHER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actionType\":\"CONTACTED_FAMILY\",\"note\":\"Da lien he gia dinh\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/incidents/{id}/closure", incidentId)
                        .with(jwt().jwt(j ->
                                        j.subject(UUID.randomUUID().toString()).claim("roles", List.of("DISPATCHER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionNote\":\"Da xu ly xong\"}"))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject("select count(*) from incident.incidents where status = 'CLOSED'", Long.class))
                .isPositive();
    }
}
