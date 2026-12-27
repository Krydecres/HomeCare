package vn.homecare.catalog.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.homecare.catalog.service.CareServiceCatalogService;
import vn.homecare.catalog.service.HospitalService;
import vn.homecare.catalog.service.PackageService;
import vn.homecare.catalog.service.PolicyService;
import vn.homecare.catalog.service.PricingService;
import vn.homecare.catalog.service.PromotionService;
import vn.homecare.catalog.service.ServiceAreaService;
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;

/** 13_RBAC + R-35 security verification for every catalog-service endpoint. */
@WebMvcTest({
    CareServiceController.class,
    AdminCatalogController.class,
    ServiceAreaController.class,
    HospitalController.class,
    AdminPolicyController.class,
    PromotionController.class,
    InternalPricingController.class,
    SkillCatalogController.class
})
@ImportAutoConfiguration({CommonSecurityAutoConfiguration.class, CommonWebAutoConfiguration.class})
@TestPropertySource(
        properties = {
            "homecare.security.public-endpoints[0]=GET /api/v1/services",
            "homecare.security.public-endpoints[1]=GET /api/v1/services/*",
            "homecare.security.public-endpoints[2]=GET /api/v1/service-areas"
        })
class CatalogSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    CareServiceCatalogService careServiceCatalogService;

    @MockitoBean
    PricingService pricingService;

    @MockitoBean
    PackageService packageService;

    @MockitoBean
    ServiceAreaService serviceAreaService;

    @MockitoBean
    HospitalService hospitalService;

    @MockitoBean
    PolicyService policyService;

    @MockitoBean
    PromotionService promotionService;

    @MockitoBean
    vn.homecare.catalog.service.SkillCatalogService skillCatalogService;

    @Test
    void skillCatalogIsOnlyAvailableToCaregivers() throws Exception {
        when(skillCatalogService.listSkills()).thenReturn(List.of());
        mvc.perform(get("/api/v1/services/skills").with(as("CAREGIVER_PENDING")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/services/skills").with(as("CUSTOMER"))).andExpect(status().isForbidden());
    }

    private static RequestPostProcessor as(String... roles) {
        return jwt().authorities(java.util.Arrays.stream(roles)
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList());
    }

    @Test
    @DisplayName("TC-US-04-002-1: khách vãng lai xem được danh mục dịch vụ và khu vực phục vụ")
    void anonymousCanReadPublicCatalog() throws Exception {
        when(careServiceCatalogService.listVisible(any())).thenReturn(List.of());
        when(serviceAreaService.listAreas()).thenReturn(List.of());
        mvc.perform(get("/api/v1/services")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/service-areas")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-US-04-005-1: chưa đăng nhập xem gói dài hạn / bệnh viện → 401")
    void anonymousCannotReadPackagesOrHospitals() throws Exception {
        mvc.perform(get("/api/v1/packages")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/hospitals")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-US-04-001-1: CUSTOMER, CAREGIVER, DISPATCHER, ACCOUNTANT không được sửa danh mục admin → 403")
    void nonAdminForbiddenOnAdminEndpoints() throws Exception {
        String serviceJson = """
                {"code":"TEST","name":"Test","category":"ELDERLY","requiresMedical":false,
                 "staffType":"CARE_WORKER","minLevel":"C1","suppliesPreparedBy":"CUSTOMER",
                 "minDurationHours":4,"requiredStaffCount":1,"requiresPrescription":false,"visible":true}
                """;
        for (String role : new String[] {"CUSTOMER", "CAREGIVER", "DISPATCHER", "ACCOUNTANT", "PARTNER_ORG"}) {
            mvc.perform(post("/api/v1/admin/services")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(serviceJson)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(put("/api/v1/admin/service-areas/GL-QNN")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(
                                    "{\"provinceCode\":\"GL\",\"provinceName\":\"Gia Lai\",\"name\":\"QNN\",\"status\":\"ACTIVE\",\"radiusMeters\":5000,\"emergencySuspension\":false}")
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("TC-US-04-006-1: ACCOUNTANT xem được danh sách chính sách nhưng tạo mới bị 403")
    void accountantCanReadPoliciesButCannotCreate() throws Exception {
        mvc.perform(get("/api/v1/admin/policies").with(as("ACCOUNTANT"))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/policies").with(as("CUSTOMER"))).andExpect(status().isForbidden());

        String policyJson = """
                {"cancelRules":{"moreThan24hRefundBps":10000},"commissionBpsByLevel":{"C1":2500},
                 "defaultHospitalShareBps":500,"platformFeeVnd":10000,"noShowFeeVnd":100000,
                 "payoutHoldHours":24,"effectiveFrom":"2026-12-01T00:00:00Z"}
                """;
        mvc.perform(post("/api/v1/admin/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(policyJson)
                        .with(as("ACCOUNTANT")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-US-04-007-1: chỉ CUSTOMER gọi được API kiểm tra mã khuyến mãi khi đặt")
    void onlyCustomerValidatesPromotions() throws Exception {
        mvc.perform(post("/api/v1/promotions/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"WELCOME\",\"orderAmountVnd\":300000}")
                        .with(as("CAREGIVER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-US-04-003-3: chỉ ROLE_SYSTEM gọi được /internal/v1/**")
    void onlySystemCallsInternalEndpoints() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/internal/v1/services/" + id + "/requirements").with(as("ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/internal/v1/policies/active").with(as("DISPATCHER"))).andExpect(status().isForbidden());
        mvc.perform(get("/internal/v1/policies/active").with(as("SYSTEM"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("US-15-005: kiểm tra 403 đầy đủ cho cập nhật giá/phụ phí admin và báo giá nội bộ")
    void pricingAdminAndInternalQuoteEnforce403() throws Exception {
        UUID id = UUID.randomUUID();
        String pricesJson =
                "{\"prices\":[{\"priceUnit\":\"HOUR\",\"caregiverLevel\":\"C1\",\"priceVnd\":100000,\"effectiveFrom\":\"2026-12-01\"}]}";
        String surchargeJson =
                "{\"surcharges\":[{\"surchargeType\":\"NIGHT\",\"rateBps\":2000,\"flatAmountVnd\":0,\"active\":true}]}";
        String quoteJson = "{\"careServiceId\":\"" + id + "\",\"priceUnit\":\"HOUR\",\"quantity\":4,"
                + "\"wardCode\":\"GL-QNN\",\"startTime\":\"2026-12-20T08:00:00Z\",\"staffCount\":1}";

        for (String role : new String[] {"CUSTOMER", "CAREGIVER", "DISPATCHER", "ACCOUNTANT", "PARTNER_ORG"}) {
            mvc.perform(put("/api/v1/admin/services/" + id + "/prices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(pricesJson)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/admin/surcharges").with(as(role))).andExpect(status().isForbidden());
            mvc.perform(put("/api/v1/admin/surcharges")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(surchargeJson)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }

        mvc.perform(post("/internal/v1/pricing/quotes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quoteJson)
                        .with(as("ADMIN")))
                .andExpect(status().isForbidden());
    }
}
