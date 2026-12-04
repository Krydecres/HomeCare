package vn.homecare.catalog.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.SecureRandom;
import java.util.Base64;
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
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.schemas=catalog",
            "spring.flyway.default-schema=catalog",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "homecare.outbox.poll-interval=PT1H"
        })
@AutoConfigureMockMvc
class CatalogIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"));

    @DynamicPropertySource
    static void randomKeys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", CatalogIntegrationTest::randomBase64Key);
        registry.add("homecare.security.lookup-hash-key", CatalogIntegrationTest::randomBase64Key);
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

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Test
    @DisplayName("TC-US-04-001-2: xem dữ liệu mẫu Quy Nhơn Nam, tạo dịch vụ + cập nhật giá + báo giá nội bộ")
    void endToEndCatalogPricingAndRequirements() throws Exception {
        mvc.perform(get("/api/v1/services").param("wardCode", "GL-QNN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        // Medical service with CARE_WORKER is rejected per Luật KBCB 2023
        mvc.perform(post("/api/v1/admin/services")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"BAD_MED","name":"Tiêm truyền sai loại NV","category":"PATIENT",
                                 "requiresMedical":true,"staffType":"CARE_WORKER","minLevel":"C2",
                                 "suppliesPreparedBy":"CUSTOMER","minDurationHours":2,"requiredStaffCount":1,
                                 "requiresPrescription":true,"visible":true}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("MEDICAL_SERVICE_REQUIRES_NURSE"));

        // Valid rehabilitation service creation
        String createdBody = mvc.perform(post("/api/v1/admin/services")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"STROKE_REHAB_HOME","name":"Tập phục hồi chức năng sau đột quỵ","category":"REHABILITATION",
                                 "requiresMedical":true,"staffType":"NURSE","minLevel":"C3",
                                 "requiredSkills":["STROKE_REHAB","VITAL_SIGNS"],
                                 "includedTasks":["Tập vận động thụ động/chủ động"],
                                 "excludedTasks":["Không châm cứu ngoài phạm vi"],
                                 "suppliesPreparedBy":"CUSTOMER","minDurationHours":2,"requiredStaffCount":1,
                                 "requiresPrescription":true,"allowedWardCodes":["GL-QNN"],"visible":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("STROKE_REHAB_HOME"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String serviceId = createdBody.replaceFirst("(?s)^.*?\"id\":\"([^\"]+)\".*", "$1");

        mvc.perform(put("/api/v1/admin/services/" + serviceId + "/prices")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prices":[{"priceUnit":"HOUR","caregiverLevel":"C3","wardCode":"GL-QNN",
                                            "priceVnd":180000,"effectiveFrom":"2026-01-01"}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].priceVnd").value(180000));

        assertThat(jdbc.queryForList("select event_type from catalog.outbox_events", String.class))
                .contains("catalog.price-changed", "audit.recorded");

        // Internal competency requirement lookup (API-SV07-019)
        mvc.perform(get("/internal/v1/services/" + serviceId + "/requirements")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SYSTEM"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requiresMedical").value(true))
                .andExpect(jsonPath("$.minLevel").value("C3"));

        // Internal price quote (API-SV07-017)
        mvc.perform(post("/internal/v1/pricing/quotes")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_SYSTEM")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"careServiceId":"%s","priceUnit":"HOUR","quantity":2,"caregiverLevel":"C3",
                                 "wardCode":"GL-QNN","startTime":"2026-12-10T02:00:00Z","staffCount":1}
                                """.formatted(serviceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseAmountVnd").value(360000))
                .andExpect(jsonPath("$.platformFeeVnd").value(10000))
                .andExpect(jsonPath("$.policyVersion").value(1));
    }

    @Test
    @DisplayName(
            "TC-US-04-006-2 & US-13-008: chính sách tạo version mới bất biến, kiểm tra % bệnh viện & tạm ngưng khẩn cấp")
    void policyVersioningPromotionsAndEmergencyAreaSuspension() throws Exception {
        // Rejects hospital share > min commission (OQ-041)
        mvc.perform(post("/api/v1/admin/policies")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cancelRules":{"moreThan24hRefundBps":10000},
                                 "commissionBpsByLevel":{"C1":2500,"C5":1500},
                                 "defaultHospitalShareBps":1600,
                                 "platformFeeVnd":10000,"noShowFeeVnd":100000,"payoutHoldHours":24,
                                 "effectiveFrom":"2026-12-05T00:00:00Z"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("HOSPITAL_SHARE_EXCEEDS_COMMISSION"));

        // Valid v2 policy with operational parameter update (US-13-006)
        mvc.perform(post("/api/v1/admin/policies")
                        .with(jwt().jwt(j -> j.subject("admin-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cancelRules":{"moreThan24hRefundBps":10000,"under4hRefundBps":5000},
                                 "commissionBpsByLevel":{"C1":2500,"C2":2200,"C3":2000,"C4":1800,"C5":1500},
                                 "defaultHospitalShareBps":600,
                                 "platformFeeVnd":10000,"noShowFeeVnd":120000,"payoutHoldHours":24,
                                 "operationalParams":{"matchingRadiusKm":15},
                                 "effectiveFrom":"2026-12-05T00:00:00Z",
                                 "changeNote":"Mở rộng bán kính ghép lên 15km"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.policyVersion").value(2))
                .andExpect(jsonPath("$.operationalParams.matchingRadiusKm").value(15));

        // Promo code creation + validation (US-04-007)
        mvc.perform(post("/api/v1/admin/promotions")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"CHAOQUYNHON","name":"Ưu đãi khách mới Quy Nhơn","discountType":"PERCENT",
                                 "discountValue":15,"maxDiscountVnd":60000,"minOrderVnd":200000,"maxUses":50,
                                 "onePerAccount":true,"compensationVoucher":false,
                                 "validFrom":"2026-01-01T00:00:00Z","validTo":"2027-12-31T00:00:00Z","active":true}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/promotions/validate")
                        .with(jwt().jwt(j -> j.subject("01936000-0000-7000-8000-000000000999"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CHAOQUYNHON\",\"orderAmountVnd\":500000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.discountAmountVnd").value(60000))
                .andExpect(jsonPath("$.platformBorne").value(true));

        // Customer interest on COMING_SOON ward (US-04-004)
        mvc.perform(post("/api/v1/service-areas/GL-QNB/interest")
                        .with(jwt().jwt(j -> j.subject("01936000-0000-7000-8000-000000000999"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"careServiceCode\":\"ELDERLY_ADL\",\"note\":\"Mong sớm mở ở Quy Nhơn Bắc\"}"))
                .andExpect(status().isCreated());

        // Emergency ward suspension (US-13-008)
        mvc.perform(put("/api/v1/admin/service-areas/GL-QNT")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"provinceCode":"GL","provinceName":"Tỉnh Gia Lai","name":"Phường Quy Nhơn Tây",
                                 "status":"SUSPENDED","radiusMeters":5000,
                                 "suspensionReason":"Bão số 9 ngập cục bộ, tạm dừng di chuyển",
                                 "suspendedUntil":"2026-12-10T00:00:00Z","emergencySuspension":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emergencySuspension").value(true));

        assertThat(jdbc.queryForList("select event_type from catalog.outbox_events", String.class))
                .contains("catalog.policy-changed");
    }
}
