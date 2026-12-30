package vn.homecare.caregiver.it;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.VerificationDocument;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.repository.WorkHistoryRepository;

@Testcontainers
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "homecare.storage.access-key-id=test-only",
            "homecare.storage.secret-access-key=test-only",
            "homecare.outbox.poll-interval=PT1H"
        })
@AutoConfigureMockMvc
class CaregiverIntegrationTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
                    DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"))
            .withInitScript("db/test/postgis.sql");

    @DynamicPropertySource
    static void keys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", CaregiverIntegrationTest::randomKey);
        registry.add("homecare.security.lookup-hash-key", CaregiverIntegrationTest::randomKey);
    }

    private static String randomKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JsonMapper json;

    @Autowired
    vn.homecare.caregiver.repository.CaregiverRepository caregiverRepository;

    @Autowired
    vn.homecare.caregiver.repository.LeaveRequestRepository leaveRequestRepository;

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    vn.homecare.caregiver.client.BookingLeaveClient bookingLeaveClient;

    @Autowired
    WorkHistoryRepository workHistories;

    @Autowired
    VerificationDocumentRepository verificationDocuments;

    @Test
    void adminCanReviewBothSidesAndScopeOfMedicalLicense() throws Exception {
        UUID accountId = UUID.randomUUID();
        String profile = mvc.perform(put("/api/v1/caregivers/me/profile")
                        .with(jwt().jwt(j -> j.subject(accountId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER_PENDING")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Medical Caregiver","dateOfBirth":"1990-01-01",
                                 "caregiverType":"NURSE_MEDICAL","skills":[],"languages":[]}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        UUID caregiverId = UUID.fromString(json.readTree(profile).path("id").asText());
        VerificationDocument license = new VerificationDocument();
        license.setCaregiverId(caregiverId);
        license.setDocumentType(DocumentType.PRACTICE_LICENSE);
        license.setFileKey("caregivers/" + caregiverId + "/license-front.png");
        license.setBackFileKey("caregivers/" + caregiverId + "/license-back.png");
        license.setDocumentNumber("GPHN-12345");
        license.setIssuingAuthority("Sở Y tế");
        license.setScopeServiceCodes("MED_001,MED_002");
        license.setIssuedAt(java.time.LocalDate.of(2025, 1, 1));
        license.setExpiresAt(java.time.LocalDate.of(2028, 1, 1));
        verificationDocuments.saveAndFlush(license);

        mvc.perform(get("/api/v1/admin/verifications/{caregiverId}", caregiverId)
                        .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documents[0].backFileUrl").isNotEmpty())
                .andExpect(jsonPath("$.documents[0].scopeServiceCodes[1]").value("MED_002"))
                .andExpect(jsonPath("$.documents[0].issuingAuthority").value("Sở Y tế"));
    }

    @Test
    void adminReviewOfAWorkplacePersistsVerifiedStatusWithoutExposingReferencesPublicly() throws Exception {
        UUID accountId = UUID.randomUUID();
        var applicant = jwt().jwt(j -> j.subject(accountId.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER_PENDING"));
        String profile = mvc.perform(put("/api/v1/caregivers/me/profile")
                        .with(applicant)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test Caregiver","dateOfBirth":"1990-01-01",
                                 "caregiverType":"CAREGIVER","skills":[],"languages":[],
                                 "workHistory":[{"organization":"Hospital A","fromDate":"2020-01-01",
                                 "referenceOneName":"Ref One","referenceOnePhone":"0900000001",
                                 "referenceOneTitle":"Manager","referenceOneRelation":"Manager",
                                 "referenceTwoName":"Ref Two","referenceTwoPhone":"0900000002",
                                 "referenceTwoTitle":"Colleague","referenceTwoRelation":"Colleague"}]}
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        UUID caregiverId = UUID.fromString(json.readTree(profile).path("id").asText());
        var history = workHistories.findByCaregiverId(caregiverId).getFirst();
        history.setDocumentKey("caregivers/" + caregiverId + "/work-histories/proof.pdf");
        history.setEvidenceType("LABOR_CONTRACT");
        workHistories.saveAndFlush(history);

        mvc.perform(post(
                                "/api/v1/admin/verifications/{caregiverId}/work-histories/{historyId}/review",
                                caregiverId,
                                history.getId())
                        .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"result":"VERIFIED","evidenceValid":true,
                                 "firstReference":{"outcome":"CONFIRMED","employmentDatesConfirmed":true,
                                 "positionConfirmed":true,"dutiesConfirmed":true,"wouldRehire":false},
                                 "secondReference":{"outcome":"UNREACHABLE"}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED"));
        assertTrue(workHistories
                .findById(history.getId())
                .orElseThrow()
                .getReferenceReview()
                .contains("employmentDatesConfirmed"));
    }

    @Test
    void seededTopicBanksAreAvailableWithoutLeakingAnswers() throws Exception {
        String accountId = UUID.randomUUID().toString();
        var pending =
                jwt().jwt(j -> j.subject(accountId)).authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER_PENDING"));
        var list = mvc.perform(get("/api/v1/caregivers/tests").with(pending))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        for (String topic : List.of(
                "FIRST_AID",
                "FALL_PREVENTION",
                "CHOKING_RESPONSE",
                "PRESSURE_CARE",
                "INFECTION_CONTROL",
                "DEMENTIA_COMMUNICATION",
                "SOS_PROTOCOL")) {
            assertTrue(list.contains("TEST_" + topic));
        }
        mvc.perform(put("/api/v1/caregivers/me/profile")
                        .with(pending)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Skill Test Caregiver","dateOfBirth":"1990-01-01",
                                 "caregiverType":"CAREGIVER","skills":[],"languages":[],"workHistory":[]}
                                """))
                .andExpect(status().isOk());
        String session = mvc.perform(post("/api/v1/caregivers/me/tests/TEST_FIRST_AID/sessions")
                        .with(pending))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questions.length()").value(5))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(session.contains("correctOptionId"));
    }

    @Test
    void testSessionCanBeSubmittedOnlyByItsOwnerAndOnlyOnce() throws Exception {
        String owner = UUID.randomUUID().toString();
        String other = UUID.randomUUID().toString();
        var pending =
                jwt().jwt(j -> j.subject(owner)).authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER_PENDING"));
        var stranger =
                jwt().jwt(j -> j.subject(other)).authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER_PENDING"));
        var admin = jwt().jwt(j -> j.subject(owner)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
        var customer = jwt().jwt(j -> j.subject(owner)).authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));

        mvc.perform(get("/api/v1/caregivers/tests").with(customer)).andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/caregivers/me/profile")
                        .with(pending)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test Caregiver","dateOfBirth":"1990-01-01",
                                 "caregiverType":"CAREGIVER","skills":[],"languages":[],"workHistory":[]}
                                """))
                .andExpect(status().isOk());

        var questions = IntStream.range(0, 20)
                .mapToObj(i -> Map.of(
                        "id",
                        "q" + i,
                        "topicCode",
                        "SAFETY",
                        "prompt",
                        "Question " + i,
                        "options",
                        List.of(Map.of("id", "a", "label", "A"), Map.of("id", "b", "label", "B")),
                        "correctOptionId",
                        "a",
                        "skillCode",
                        "SAFE_TRANSFER"))
                .toList();
        mvc.perform(post("/api/v1/caregivers/admin/tests")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "testCode",
                                "SAFETY",
                                "questions",
                                questions,
                                "passingScore",
                                80,
                                "timeLimitMinutes",
                                30))))
                .andExpect(status().isCreated());
        var response = mvc.perform(
                        post("/api/v1/caregivers/me/tests/SAFETY/sessions").with(pending))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questions.length()").value(5))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String session = json.readTree(response).path("sessionId").asText();
        var answers = new java.util.HashMap<String, String>();
        json.readTree(response)
                .path("questions")
                .forEach(q -> answers.put(q.path("id").asText(), "a"));
        String body = json.writeValueAsString(Map.of("answers", answers));
        String path = "/api/v1/caregivers/me/tests/SAFETY/attempts";
        mvc.perform(post(path)
                        .param("sessionId", session)
                        .with(stranger)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());
        mvc.perform(post(path)
                        .param("sessionId", session)
                        .with(pending)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passed").value(true));
        mvc.perform(post(path)
                        .param("sessionId", session)
                        .with(pending)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void partialLeaveShiftCancelPersistsPendingLeaveInDbAndDoesNotDuplicateOnRetry() throws Exception {
        UUID accountId = UUID.randomUUID();
        vn.homecare.caregiver.entity.Caregiver caregiver = new vn.homecare.caregiver.entity.Caregiver();
        caregiver.setAccountId(accountId);
        caregiver.setFullName("Test Caregiver");
        caregiver.setCaregiverType(vn.homecare.caregiver.entity.CaregiverType.CAREGIVER);
        caregiver.setStatus(vn.homecare.caregiver.entity.CaregiverStatus.ACTIVE);
        caregiver = caregiverRepository.save(caregiver);

        java.time.Instant from = java.time.Instant.now().plus(java.time.Duration.ofHours(5));
        java.time.Instant to = from.plus(java.time.Duration.ofDays(2));
        UUID shift1 = UUID.randomUUID();
        UUID shift2 = UUID.randomUUID();

        org.mockito.Mockito.when(bookingLeaveClient.listMyShifts(
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.eq(from),
                        org.mockito.ArgumentMatchers.eq(to)))
                .thenReturn(java.util.List.of(
                        new vn.homecare.caregiver.dto.response.ShiftSummaryResponse(
                                shift1,
                                UUID.randomUUID(),
                                "S-1",
                                null,
                                null,
                                from.plusSeconds(3600),
                                from.plusSeconds(7200),
                                "ASSIGNED",
                                caregiver.getId(),
                                null,
                                0,
                                "21550",
                                null),
                        new vn.homecare.caregiver.dto.response.ShiftSummaryResponse(
                                shift2,
                                UUID.randomUUID(),
                                "S-2",
                                null,
                                null,
                                from.plusSeconds(10800),
                                from.plusSeconds(14400),
                                "ASSIGNED",
                                caregiver.getId(),
                                null,
                                0,
                                "21550",
                                null)));
        org.mockito.Mockito.doThrow(new org.springframework.web.client.RestClientException("timeout"))
                .when(bookingLeaveClient)
                .cancelShift(
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.eq(shift2),
                        org.mockito.ArgumentMatchers.any());

        var caregiverJwt = jwt().jwt(j -> j.subject(accountId.toString()).claim("accountId", accountId.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER"));
        String payload = json.writeValueAsString(
                new vn.homecare.caregiver.dto.request.CreateLeaveRequest(from, to, "Nghỉ phép", true));

        mvc.perform(post("/api/v1/caregivers/me/leave-requests")
                        .with(caregiverJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("SHIFT_TRANSFER_PARTIAL_FAILURE"));

        var savedLeaves = leaveRequestRepository.findByCaregiverIdOrderByFromAtDesc(caregiver.getId());
        org.assertj.core.api.Assertions.assertThat(savedLeaves).hasSize(1);
        org.assertj.core.api.Assertions.assertThat(savedLeaves.get(0).getStatus())
                .isEqualTo(vn.homecare.caregiver.entity.LeaveStatus.PENDING);

        org.mockito.Mockito.doNothing()
                .when(bookingLeaveClient)
                .cancelShift(
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.eq(shift2),
                        org.mockito.ArgumentMatchers.any());

        mvc.perform(post("/api/v1/caregivers/me/leave-requests")
                        .with(caregiverJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        var afterRetry = leaveRequestRepository.findByCaregiverIdOrderByFromAtDesc(caregiver.getId());
        org.assertj.core.api.Assertions.assertThat(afterRetry).hasSize(1);
        org.assertj.core.api.Assertions.assertThat(afterRetry.get(0).getStatus())
                .isEqualTo(vn.homecare.caregiver.entity.LeaveStatus.APPROVED);
    }
}
