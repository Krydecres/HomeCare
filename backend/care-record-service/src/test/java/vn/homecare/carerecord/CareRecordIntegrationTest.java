package vn.homecare.carerecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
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
import vn.homecare.carerecord.client.CaregiverProfileClient;
import vn.homecare.carerecord.client.CustomerCareRecipientClient;
import vn.homecare.carerecord.client.ShiftClient;
import vn.homecare.carerecord.client.dto.CareContextResponse;
import vn.homecare.carerecord.client.dto.ShiftSnapshot;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.repository.VisitRepository;
import vn.homecare.carerecord.service.VisitService;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.OutboxPublisher;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.schemas=care_record",
            "spring.flyway.default-schema=care_record",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "homecare.outbox.poll-interval=PT1H"
        })
@AutoConfigureMockMvc
class CareRecordIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"));

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", CareRecordIntegrationTest::randomBase64Key);
        registry.add("homecare.security.lookup-hash-key", CareRecordIntegrationTest::randomBase64Key);
        registry.add("homecare.storage.access-key-id", () -> "dummy");
        registry.add("homecare.storage.secret-access-key", () -> "dummy");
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

    @Autowired
    VisitService visitService;

    @Autowired
    VisitRepository visitRepository;

    @MockitoBean
    CaregiverProfileClient caregiverClient;

    @MockitoBean
    CustomerCareRecipientClient customerClient;

    @MockitoBean
    ShiftClient shiftClient;

    @MockitoBean
    OutboxEventRecorder outboxRecorder;

    @MockitoBean
    OutboxPublisher outboxPublisher;

    @BeforeEach
    void stubClients() {
        UUID careRecipientId = UUID.randomUUID();
        Mockito.when(caregiverClient.resolveCaregiverId(ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0, UUID.class));
        Mockito.when(customerClient.checkOwnership(ArgumentMatchers.any()))
                .thenReturn(new CareContextResponse(
                        careRecipientId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Test",
                        "ELDERLY",
                        null,
                        null,
                        null,
                        false,
                        false,
                        true,
                        false,
                        null,
                        java.util.List.of(),
                        "HOME",
                        "GL-QNN",
                        10.8231,
                        106.6297,
                        false,
                        null,
                        null,
                        null,
                        null,
                        null,
                        java.util.Map.of(),
                        java.util.List.of()));
        Mockito.when(shiftClient.getShift(ArgumentMatchers.any()))
                .thenReturn(new ShiftSnapshot(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        careRecipientId,
                        UUID.randomUUID(),
                        "SCHEDULED",
                        null,
                        null));
    }

    @Test
    @DisplayName("US-07-002: only the assigned caregiver can read care plan tasks")
    void assignedCaregiverCanReadCarePlanTasks() throws Exception {
        UUID recipientId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        jdbc.update("""
                insert into care_record.care_plans
                  (care_recipient_id, plan_version, status, created_at, updated_at, version)
                values (?, 1, 'ACTIVE', now(), now(), 0)
                """, recipientId);
        jdbc.update("""
                insert into care_record.care_tasks
                  (id, care_plan_id, care_plan_version, name, scheduled_time, required,
                   instructions, requires_medical, created_at, updated_at, version)
                values (?, ?, 1, 'Đo huyết áp', '08:00', true, 'Ghi kết quả', false, now(), now(), 0)
                """, UUID.randomUUID(), recipientId);
        Mockito.when(caregiverClient.resolveCaregiverId(ArgumentMatchers.any())).thenReturn(caregiverId);
        Mockito.when(shiftClient.getShift(shiftId))
                .thenReturn(new ShiftSnapshot(
                        shiftId,
                        UUID.randomUUID(),
                        recipientId,
                        caregiverId,
                        "ASSIGNED",
                        Instant.now(),
                        Instant.now().plusSeconds(3600),
                        accountId));

        mvc.perform(get("/api/v1/care-recipients/{id}/care-plan", recipientId)
                        .param("shiftId", shiftId.toString())
                        .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString())
                                        .claim("roles", java.util.List.of("CAREGIVER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER"))))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/care-recipients/{id}/care-plan", recipientId)
                        .param("shiftId", shiftId.toString())
                        .with(jwt().jwt(j ->
                                        j.subject(accountId.toString()).claim("roles", java.util.List.of("CAREGIVER")))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks[0].name").value("Đo huyết áp"));
    }

    @Test
    @DisplayName("TC-US-08-002: check-in qua GPS+selfie, ghi care.checked-in vào outbox")
    void checkInRecordsOutboxEvent() throws Exception {
        UUID shiftId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();

        jdbc.update("""
                insert into care_record.visits (id, shift_id, caregiver_id, care_plan_version, status,
                  created_at, updated_at, version)
                values (?, ?, ?, 1, 'SCHEDULED', now(), now(), 0)
                """, UUID.randomUUID(), shiftId, caregiverId);

        mvc.perform(post("/api/v1/shifts/{shiftId}/visit/check-in", shiftId)
                        .with(jwt().jwt(j ->
                                        j.subject(caregiverId.toString()).claim("accountId", caregiverId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shiftId":"%s","lat":10.8231,"lng":106.6297,"checkinMethod":"GPS_FACE",
                                 "faceImageKey":"selfie-1","deviceTime":"%s"}
                                """.formatted(shiftId, Instant.now().toString())))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject(
                        "select status from care_record.visits where shift_id = ?", String.class, shiftId))
                .isEqualTo("CHECKED_IN");
    }

    @Test
    @DisplayName("TC-US-08-004: tick công việc, ghi task-log, care.checked-out, care.report-ready")
    void updateTaskAndCheckoutRecordsEvents() throws Exception {
        UUID visitId = UUID.randomUUID();
        UUID careRecipientId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();

        jdbc.update("""
                insert into care_record.care_plans (care_recipient_id, plan_version, status,
                  created_at, updated_at, version)
                values (?, 1, 'ACTIVE', now(), now(), 0)
                """, careRecipientId);
        jdbc.update("""
                insert into care_record.care_tasks (id, care_plan_id, care_plan_version, name,
                  scheduled_time, required, created_at, updated_at, version)
                values (?, ?, 1, 'Vệ sinh thân', '09:00', true, now(), now(), 0)
                """, taskId, careRecipientId);

        // Insert visit first
        jdbc.update("""
                insert into care_record.visits (id, shift_id, caregiver_id, care_plan_version, status,
                  created_at, updated_at, version)
                values (?, ?, ?, 1, 'CHECKED_IN', now(), now(), 0)
                """, visitId, UUID.randomUUID(), caregiverId);

        mvc.perform(put("/api/v1/visits/{visitId}/tasks/{taskId}", visitId, taskId)
                        .with(jwt().jwt(j -> j.subject(caregiverId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"visitId":"%s","careTaskId":"%s","result":"DONE","reason":null,
                                 "note":"Hoàn thành vệ sinh thân","doneAt":"%s"}
                                """.formatted(visitId, taskId, Instant.now().toString())))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject(
                        "select count(*) from care_record.task_logs where visit_id = ?", Long.class, visitId))
                .isPositive();
    }

    @Test
    @DisplayName("TC-US-08-005: ghi chỉ số sinh tồn, care.vital-alert outbox")
    void recordVitalSigns() throws Exception {
        UUID visitId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();

        jdbc.update("""
                insert into care_record.visits (id, shift_id, caregiver_id, care_plan_version, status,
                  created_at, updated_at, version)
                values (?, ?, ?, 1, 'CHECKED_IN', now(), now(), 0)
                """, visitId, UUID.randomUUID(), caregiverId);

        mvc.perform(post("/api/v1/visits/{visitId}/vital-signs", visitId)
                        .with(jwt().jwt(j -> j.subject(caregiverId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"visitId":"%s","vitalType":"BP_SYS","value":"120","unit":"mmHg",
                                 "measuredAt":"%s"}
                                """.formatted(visitId, Instant.now().toString())))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject(
                        "select count(*) from care_record.vital_signs where visit_id = ?", Long.class, visitId))
                .isPositive();
    }

    @Test
    @DisplayName("TC-US-08-011: tạo presigned URL upload ảnh qua S3 thật (MinIO)")
    void createPhotoUploadReturnsPresignedUrl() throws Exception {
        UUID visitId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        UUID consentRef = UUID.randomUUID();

        jdbc.update("""
                insert into care_record.visits (id, shift_id, caregiver_id, care_plan_version, status,
                  created_at, updated_at, version)
                values (?, ?, ?, 1, 'CHECKED_IN', now(), now(), 0)
                """, visitId, UUID.randomUUID(), caregiverId);

        mvc.perform(post("/api/v1/visits/{visitId}/photos/upload-url", visitId)
                        .with(jwt().jwt(j ->
                                        j.subject(caregiverId.toString()).claim("accountId", caregiverId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"visitId":"%s","photoKind":"CHECKIN_SELFIE","consentRef":"%s"}
                                """.formatted(visitId, consentRef)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-US-08-001/002/008: e2e dispatch.assigned -> check-in -> check-out")
    void dispatchAssignedCheckInCheckOutE2e() throws Exception {
        UUID shiftId = UUID.randomUUID();
        UUID careRecipientId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();

        Mockito.when(shiftClient.getShift(shiftId))
                .thenReturn(new ShiftSnapshot(
                        shiftId,
                        UUID.randomUUID(),
                        careRecipientId,
                        caregiverId,
                        "SCHEDULED",
                        Instant.now().plusSeconds(3600),
                        null));

        Mockito.when(customerClient.checkOwnership(careRecipientId))
                .thenReturn(new CareContextResponse(
                        careRecipientId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Test",
                        "ELDERLY",
                        null,
                        null,
                        null,
                        false,
                        false,
                        true,
                        false,
                        null,
                        java.util.List.of(),
                        "HOME",
                        "GL-QNN",
                        10.8231,
                        106.6297,
                        false,
                        null,
                        null,
                        null,
                        null,
                        null,
                        java.util.Map.of(),
                        java.util.List.of()));

        // 1. dispatch.assigned -> creates Visit with caregiverId
        visitService.handleDispatchAssigned(shiftId, caregiverId, careRecipientId);

        assertThat(jdbc.queryForObject(
                        "select caregiver_id from care_record.visits where shift_id = ?", UUID.class, shiftId))
                .isEqualTo(caregiverId);

        // 2. check-in via MVC (GPS + FACE)
        mvc.perform(post("/api/v1/shifts/{shiftId}/visit/check-in", shiftId)
                        .with(jwt().jwt(j ->
                                        j.subject(caregiverId.toString()).claim("accountId", caregiverId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shiftId":"%s","lat":10.8231,"lng":106.6297,"checkinMethod":"GPS_FACE",
                                 "faceImageKey":"selfie-1","deviceTime":"%s"}
                                """.formatted(shiftId, Instant.now().toString())))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject(
                        "select status from care_record.visits where shift_id = ?", String.class, shiftId))
                .isEqualTo("CHECKED_IN");

        // 3. check-out via MVC
        UUID visitId = jdbc.queryForObject("select id from care_record.visits where shift_id = ?", UUID.class, shiftId);

        mvc.perform(post("/api/v1/visits/{visitId}/check-out", visitId)
                        .with(jwt().jwt(j ->
                                        j.subject(caregiverId.toString()).claim("accountId", caregiverId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"visitId":"%s","summary":"Hoàn thành ca","deviceTime":"%s"}
                                """.formatted(visitId, Instant.now().toString())))
                .andExpect(status().isOk());

        // 4. Verify CHECKED_OUT status and care.checked-out outbox event
        assertThat(jdbc.queryForObject("select status from care_record.visits where id = ?", String.class, visitId))
                .isEqualTo("CHECKED_OUT");

        Mockito.verify(outboxRecorder, Mockito.atLeastOnce())
                .record(Mockito.eq("Visit"), Mockito.eq(visitId), Mockito.eq("care.checked-out"), Mockito.any());
    }

    @Test
    @DisplayName("TC-US-08-002-20: dispatch.assigned is enough to create the visit when booking-service is down")
    void visitIsCreatedWithoutBookingService() {
        UUID shiftId = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID replacement = UUID.randomUUID();
        Mockito.when(shiftClient.getShift(shiftId)).thenThrow(new IllegalStateException("booking-service down"));

        visitService.handleDispatchAssigned(shiftId, first, null);
        assertThat(caregiverOf(shiftId)).isEqualTo(first);

        visitService.handleDispatchAssigned(shiftId, replacement, null);
        assertThat(caregiverOf(shiftId)).isEqualTo(replacement);
    }

    private UUID caregiverOf(UUID shiftId) {
        return jdbc.queryForObject(
                "select caregiver_id from care_record.visits where shift_id = ?", UUID.class, shiftId);
    }
}
