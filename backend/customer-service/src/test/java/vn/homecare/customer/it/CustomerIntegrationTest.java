package vn.homecare.customer.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import vn.homecare.common.storage.FileStorageService;
import vn.homecare.customer.client.CatalogAreaView;
import vn.homecare.customer.client.CatalogHospitalView;
import vn.homecare.customer.client.CatalogLookupClient;
import vn.homecare.customer.event.AccountEventListener;

@Testcontainers
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.schemas=customer",
            "spring.flyway.default-schema=customer",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "KC_SECRET_CUSTOMER_SERVICE=test-only",
            "homecare.outbox.poll-interval=PT1H"
        })
@AutoConfigureMockMvc
class CustomerIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"));

    @DynamicPropertySource
    static void randomKeys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", CustomerIntegrationTest::randomBase64Key);
        registry.add("homecare.security.lookup-hash-key", CustomerIntegrationTest::randomBase64Key);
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
    AccountEventListener accountEventListener;

    @MockitoBean
    CatalogLookupClient catalogLookupClient;

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    FileStorageService fileStorageService;

    @Test
    @DisplayName(
            "TC-US-02-001..012 & US-14-005: tạo hồ sơ, mã hóa sức khỏe, sống 1 mình ≥2 liên hệ, giám hộ & cửa sổ 24h")
    void endToEndCareRecipientEncryptedHealthGuardianshipAndTimeWindow() throws Exception {
        UUID customerAccId = UUID.fromString("01936000-0000-7000-8000-000000001001");
        UUID sisterAccId = UUID.fromString("01936000-0000-7000-8000-000000001002");
        UUID caregiverAccId = UUID.fromString("01936000-0000-7000-8000-000000002001");
        UUID hospitalId = UUID.fromString("01936000-0000-7000-8000-000000000501");

        when(catalogLookupClient.getServiceArea(anyString()))
                .thenReturn(new CatalogAreaView("GL-QNN", "GL", "Tỉnh Gia Lai", "Phường Quy Nhơn Nam", "ACTIVE"));
        when(catalogLookupClient.getHospital(hospitalId))
                .thenReturn(new CatalogHospitalView(
                        hospitalId, "BV Đa khoa Tỉnh Gia Lai", "GL-QNN", 13.7695, 109.2286, true));

        // 1. Create care recipient living alone, bedridden, 84kg -> triggers two-caregiver warning +
        // care-recipient.created
        String createdJson = mvc.perform(post("/api/v1/care-recipients")
                        .with(jwt().jwt(j -> j.subject(customerAccId.toString())
                                        .claim("accountId", customerAccId.toString())
                                        .claim("name", "Lê Minh Quân"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Bà Trần Thị Lan","dateOfBirth":"1945-03-15","gender":"FEMALE",
                                 "relationship":"Mẹ ruột","recipientType":"ELDERLY","mobilityLevel":"BEDRIDDEN",
                                 "cognitiveStatus":"IMPAIRED","dependencyLevel":"FULL","livesAlone":true,
                                 "weightKg":84.5,"heightCm":156,"wardCode":"GL-QNN"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requiresTwoCaregiversWarning").value(true))
                .andExpect(jsonPath("$.highDependencyAloneSuggestion").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String recipientId = createdJson.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

        // 2. Update baseline health profile -> encrypted at rest in DB, hidden infectious disease name for caregiver
        mvc.perform(put("/api/v1/care-recipients/" + recipientId + "/health-profile")
                        .with(jwt().jwt(j -> j.subject(customerAccId.toString())
                                        .claim("accountId", customerAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"conditions":"Tai biến mạch máu não, Tăng huyết áp",
                                 "allergies":"Dị ứng Penicillin","medications":"Amlodipin 5mg sáng",
                                 "medicalDevices":["TUBE_FEEDING"],"riskFlags":["FALL","PRESSURE_ULCER"],
                                 "infectiousPpeRequired":true,"infectiousDiscloseName":false,
                                 "infectiousDetail":"Viêm gan B mạn"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileVersion").value(1));

        String rawAllergiesInDb = jdbc.queryForObject(
                "select allergies_enc from customer.health_profiles where care_recipient_id = ?::uuid",
                String.class,
                recipientId);
        assertThat(rawAllergiesInDb).startsWith("v1:").doesNotContain("Penicillin");

        // 3. Home + Hospital address (US-02-003, US-02-012)
        mvc.perform(post("/api/v1/care-recipients/" + recipientId + "/addresses")
                        .with(jwt().jwt(j -> j.subject(customerAccId.toString())
                                        .claim("accountId", customerAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"locationType":"HOSPITAL","provinceCode":"GL","provinceName":"Tỉnh Gia Lai",
                                 "wardCode":"GL-QNN","hospitalId":"%s","department":"Khoa Nội Thần Kinh",
                                 "floor":"3","room":"305","bed":"G12","hasIndoorCamera":false,
                                 "requiresWardRegistration":true,"defaultAddress":true}
                                """.formatted(hospitalId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.serviceAreaActive").value(true));

        // 4. Emergency contacts: livesAlone=true rejects 1 contact, accepts 2 contacts in GL
        mvc.perform(put("/api/v1/care-recipients/" + recipientId + "/emergency-contacts")
                        .with(jwt().jwt(j -> j.subject(customerAccId.toString())
                                        .claim("accountId", customerAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contacts":[{"fullName":"Lê Minh Quân","relationship":"Con trai",
                                              "phone":"0912345678","provinceCode":"GL","priority":1,"hasHouseKey":true}]}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("EMERGENCY_CONTACT_REQUIRED"));

        mvc.perform(put("/api/v1/care-recipients/" + recipientId + "/emergency-contacts")
                        .with(jwt().jwt(j -> j.subject(customerAccId.toString())
                                        .claim("accountId", customerAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contacts":[
                                  {"fullName":"Lê Minh Quân","relationship":"Con trai","phone":"0912345678","provinceCode":"GL","priority":1,"hasHouseKey":true},
                                  {"fullName":"Lê Thu Hà","relationship":"Con gái","phone":"0987654321","provinceCode":"GL","priority":2,"hasHouseKey":false}
                                ]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 5. Guardian invitation & acceptance (US-02-006): VIEWER cannot edit health profile
        String inviteJson = mvc.perform(post("/api/v1/care-recipients/" + recipientId + "/guardian-invitations")
                        .with(jwt().jwt(j -> j.subject(customerAccId.toString())
                                        .claim("accountId", customerAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"0987654321\",\"guardianRole\":\"VIEWER\",\"notifyShifts\":true}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String token = inviteJson.replaceAll(".*\"inviteToken\":\"([^\"]+)\".*", "$1");

        mvc.perform(post("/api/v1/guardian-invitations/" + token + "/accept")
                        .with(jwt().jwt(j -> j.subject(sisterAccId.toString())
                                        .claim("accountId", sisterAccId.toString())
                                        .claim("name", "Lê Thu Hà"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardianRole").value("VIEWER"));

        mvc.perform(put("/api/v1/care-recipients/" + recipientId + "/health-profile")
                        .with(jwt().jwt(j ->
                                        j.subject(sisterAccId.toString()).claim("accountId", sisterAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"conditions\":\"Thử sửa trái quyền\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("INSUFFICIENT_GUARDIAN_ROLE"));

        // 6. US-14-005: Caregiver denied before shift assignment, allowed inside 24h shift window (with hidden
        // infectious detail!)
        mvc.perform(get("/api/v1/care-recipients/" + recipientId)
                        .with(jwt().jwt(j -> j.subject(caregiverAccId.toString())
                                        .claim("accountId", caregiverAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_WINDOW_CLOSED"));

        Instant now = Instant.now();
        String dispatchPayload = """
                {"eventId":"%s","eventType":"dispatch.assigned","occurredAt":"%s","producer":"dispatch-service",
                 "correlationId":"corr-1","version":1,
                 "payload":{"shiftId":"%s","careRecipientId":"%s","caregiverAccountId":"%s",
                            "caregiverName":"Điều dưỡng Nguyễn Thu Thủy","startTime":"%s","endTime":"%s"}}
                """.formatted(
                        UUID.randomUUID(),
                        now,
                        UUID.randomUUID(),
                        recipientId,
                        caregiverAccId,
                        now.plusSeconds(3600),
                        now.plusSeconds(18000));
        accountEventListener.onDispatchAssigned(new Message(dispatchPayload.getBytes(StandardCharsets.UTF_8)));

        mvc.perform(get("/api/v1/care-recipients/" + recipientId)
                        .with(jwt().jwt(j -> j.subject(caregiverAccId.toString())
                                        .claim("accountId", caregiverAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.healthProfile.infectiousPpeRequired").value(true))
                .andExpect(jsonPath("$.healthProfile.infectiousDetail").isEmpty());

        // 7. Internal care-context contract (API-SV05-017) matches notification-service CareContextView
        mvc.perform(get("/internal/v1/care-recipients/" + recipientId + "/care-context")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SYSTEM"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.careRecipientId").value(recipientId))
                .andExpect(jsonPath("$.livesAlone").value(true))
                .andExpect(jsonPath("$.emergencyContacts[0].phone").value("0912345678"));

        assertThat(jdbc.queryForList("select event_type from customer.outbox_events", String.class))
                .contains("care-recipient.created", "care-recipient.updated", "audit.recorded");
    }
}
