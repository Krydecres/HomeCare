package vn.homecare.review.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import vn.homecare.review.client.BookingShiftVerificationClient;
import vn.homecare.review.event.ShiftCompletedEventListener;

@Testcontainers
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.schemas=review",
            "spring.flyway.default-schema=review",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "KC_SECRET_REVIEW_SERVICE=test-only",
            "homecare.outbox.poll-interval=PT1H"
        })
@AutoConfigureMockMvc
class ReviewIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"));

    @DynamicPropertySource
    static void randomKeys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", ReviewIntegrationTest::randomBase64Key);
        registry.add("homecare.security.lookup-hash-key", ReviewIntegrationTest::randomBase64Key);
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
    ShiftCompletedEventListener shiftCompletedEventListener;

    @MockitoBean
    BookingShiftVerificationClient bookingShiftClient;

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Test
    @DisplayName(
            "TC-US-12-001..007: nhận shift.completed → đánh giá 2 chiều, lọc từ cấm, tính điểm uy tín, khiếu nại & tranh chấp")
    void endToEndReviewsModerationReputationAndDisputes() throws Exception {
        UUID shift1 = UUID.randomUUID();
        UUID shift2 = UUID.randomUUID();
        UUID customerAccId = UUID.fromString("01936000-0000-7000-8000-000000003001");
        UUID caregiverAccId = UUID.fromString("01936000-0000-7000-8000-000000003002");
        UUID caregiverId = UUID.fromString("01936000-0000-7000-8000-000000004001");
        UUID dispatcherAccId = UUID.fromString("01936000-0000-7000-8000-000000005001");

        Instant now = Instant.now();
        for (UUID sId : new UUID[] {shift1, shift2}) {
            String msg = """
                    {"eventId":"%s","eventType":"shift.completed","occurredAt":"%s","producer":"booking-service",
                     "correlationId":"c-1","version":1,
                     "payload":{"shiftId":"%s","customerAccountId":"%s","caregiverId":"%s",
                                "caregiverAccountId":"%s","completedAt":"%s","wardCode":"GL-QNN"}}
                    """.formatted(
                    UUID.randomUUID(), now, sId, customerAccId, caregiverId, caregiverAccId, now.minusSeconds(1800));
            shiftCompletedEventListener.onShiftCompleted(new Message(msg.getBytes(StandardCharsets.UTF_8)));
        }

        // 1. Customer submits 5-star review -> anonymized display name + updates reputation
        mvc.perform(post("/api/v1/reviews")
                        .with(jwt().jwt(j -> j.subject(customerAccId.toString())
                                        .claim("accountId", customerAccId.toString())
                                        .claim("name", "Phạm Minh Tuấn"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shiftId":"%s","targetType":"CAREGIVER","targetId":"%s","rating":5,
                                 "punctualityRating":5,"skillRating":5,"attitudeRating":5,"hygieneRating":5,
                                 "comment":"Điều dưỡng rất chu đáo, đúng giờ."}
                                """.formatted(shift1, caregiverId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewerDisplayMasked").value("Phạm M. ***"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        // 2. Caregiver submits private environment review -> NOT exposed on public caregiver reviews endpoint
        mvc.perform(post("/api/v1/reviews")
                        .with(jwt().jwt(j -> j.subject(caregiverAccId.toString())
                                        .claim("accountId", caregiverAccId.toString())
                                        .claim("name", "Nguyễn Thu Thủy"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shiftId":"%s","targetType":"CUSTOMER","targetId":"%s","rating":4,
                                 "conditionMismatch":true,"comment":"Bệnh nhân thực tế nằm tại giường"}
                                """.formatted(shift1, customerAccId)))
                .andExpect(status().isCreated());

        // 3. Review containing profanity -> auto-held in PENDING_MODERATION, then hidden by Admin
        String flaggedJson = mvc.perform(post("/api/v1/reviews")
                        .with(jwt().jwt(j -> j.subject(customerAccId.toString())
                                        .claim("accountId", customerAccId.toString())
                                        .claim("name", "Phạm Minh Tuấn"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shiftId":"%s","targetType":"CAREGIVER","targetId":"%s","rating":1,
                                 "lowRatingReasons":["ATTITUDE"],"comment":"Thái độ lừa đảo quá tệ"}
                                """.formatted(shift2, caregiverId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_MODERATION"))
                .andExpect(jsonPath("$.suggestComplaint").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String flaggedReviewId = flaggedJson.replaceFirst("(?s)^.*?\"id\":\"([^\"]+)\".*", "$1");

        mvc.perform(post("/api/v1/admin/reviews/" + flaggedReviewId + "/moderation")
                        .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"HIDDEN\",\"reason\":\"Ngôn từ cấm theo quy chế\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"));

        // Public caregiver reviews only has the 1 PUBLISHED 5-star review; reputation reflects 5.0 average = 100.00!
        mvc.perform(get("/api/v1/caregivers/" + caregiverId + "/reviews")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mvc.perform(get("/api/v1/reviews/reputation/" + caregiverId)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(100.0));

        // 4. Off-platform deal complaint -> strike #1 + dispute.opened -> dispatcher resolves -> dispute.resolved
        String complaintBody = mvc.perform(post("/api/v1/complaints")
                        .with(jwt().jwt(j -> j.subject(customerAccId.toString())
                                        .claim("accountId", customerAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shiftId":"%s","targetCaregiverId":"%s","category":"OFF_PLATFORM_DEAL",
                                 "description":"Nhân viên nhắn riêng gạ nhận ca ngoài app giảm 10%%"}
                                """.formatted(shift2, caregiverId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.offPlatformStrikeNumber").value(1))
                .andExpect(jsonPath("$.rewardVoucherEligible").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String complaintId = complaintBody.replaceFirst("(?s)^.*?\"id\":\"([^\"]+)\".*", "$1");

        mvc.perform(post("/api/v1/complaints/" + complaintId + "/responses")
                        .with(jwt().jwt(j -> j.subject(caregiverAccId.toString())
                                        .claim("accountId", caregiverAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Tôi xin giải trình nội dung tin nhắn\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_DISPUTE"));

        String disputeBody = mvc.perform(
                        post("/api/v1/disputes/" + complaintId + "/resolution")
                                .with(jwt().jwt(j -> j.subject(dispatcherAccId.toString())
                                                .claim("accountId", dispatcherAccId.toString()))
                                        .authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER")))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"decision\":\"WARNING\",\"refundAmountVnd\":50000,\"decisionNote\":\"Cảnh cáo vi phạm lần 1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("WARNING"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String disputeId = disputeBody.replaceFirst("(?s)^.*?\"id\":\"([^\"]+)\".*", "$1");

        // 5. One-time appeal allowed, second appeal rejected with 409 APPEAL_LIMIT_REACHED
        mvc.perform(post("/api/v1/disputes/" + disputeId + "/appeal")
                        .with(jwt().jwt(j -> j.subject(caregiverAccId.toString())
                                        .claim("accountId", caregiverAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appealNote\":\"Xin xem xét lại bằng chứng chat\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/disputes/" + disputeId + "/appeal")
                        .with(jwt().jwt(j -> j.subject(caregiverAccId.toString())
                                        .claim("accountId", caregiverAccId.toString()))
                                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appealNote\":\"Khiếu nại lần 2\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("APPEAL_LIMIT_REACHED"));

        assertThat(jdbc.queryForList("select event_type from review.outbox_events", String.class))
                .contains("review.submitted", "dispute.opened", "dispute.resolved", "audit.recorded");
    }
}
