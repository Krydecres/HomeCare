package vn.homecare.customer.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;
import vn.homecare.customer.service.CareAddressService;
import vn.homecare.customer.service.CareRecipientService;
import vn.homecare.customer.service.CaregiverPreferenceService;
import vn.homecare.customer.service.CustomerService;
import vn.homecare.customer.service.EmergencyContactService;
import vn.homecare.customer.service.GuardianshipService;
import vn.homecare.customer.service.HealthProfileService;
import vn.homecare.customer.service.RecipientConsentService;

/** 13_RBAC + R-35 security verification for every customer-service controller. */
@WebMvcTest({
    CustomerController.class,
    CareRecipientController.class,
    GuardianInvitationController.class,
    ElderController.class,
    InternalCareContextController.class
})
@ImportAutoConfiguration({CommonSecurityAutoConfiguration.class, CommonWebAutoConfiguration.class})
class CustomerSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    CustomerService customerService;

    @MockitoBean
    CareRecipientService careRecipientService;

    @MockitoBean
    HealthProfileService healthProfileService;

    @MockitoBean
    CareAddressService careAddressService;

    @MockitoBean
    EmergencyContactService emergencyContactService;

    @MockitoBean
    GuardianshipService guardianshipService;

    @MockitoBean
    RecipientConsentService recipientConsentService;

    @MockitoBean
    CaregiverPreferenceService caregiverPreferenceService;

    private static RequestPostProcessor as(String... roles) {
        return jwt().authorities(java.util.Arrays.stream(roles)
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList());
    }

    @Test
    @DisplayName("TC-US-02-001-1: chưa đăng nhập truy cập hồ sơ khách / người được chăm sóc → 401")
    void anonymousRejected() throws Exception {
        mvc.perform(get("/api/v1/customers/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/care-recipients")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/elder/home")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-US-02-001-2: CAREGIVER, ADMIN, ACCOUNTANT không được tạo hoặc sửa hồ sơ người được chăm sóc → 403")
    void nonCustomerCannotMutateRecipients() throws Exception {
        String createJson = """
                {"fullName":"Bà Nguyễn Thị Mai","dateOfBirth":"1948-05-10","gender":"FEMALE",
                 "relationship":"ME","mobilityLevel":"ASSISTED","cognitiveStatus":"ALERT"}
                """;
        for (String role : new String[] {"CAREGIVER", "ADMIN", "ACCOUNTANT", "DISPATCHER", "ELDER"}) {
            mvc.perform(post("/api/v1/care-recipients")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createJson)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(put("/api/v1/care-recipients/" + UUID.randomUUID() + "/health-profile")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"conditions\":\"Tăng huyết áp\"}")
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("TC-US-02-008-1: chỉ role ELDER mới truy cập được /api/v1/elder/home")
    void onlyElderAccessesElderHome() throws Exception {
        mvc.perform(get("/api/v1/elder/home").with(as("CUSTOMER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/elder/home").with(as("CAREGIVER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/elder/home").with(as("ELDER"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-US-14-005-2: ACCOUNTANT và PARTNER_ORG bị chặn xem chi tiết hồ sơ sức khỏe → 403")
    void accountantAndPartnerForbiddenFromCareRecipientDetail() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/api/v1/care-recipients/" + id).with(as("ACCOUNTANT"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/care-recipients/" + id).with(as("PARTNER_ORG")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-US-05-001-1: chỉ ROLE_SYSTEM gọi được /internal/v1/care-recipients/{id}/care-context")
    void onlySystemCallsInternalCareContext() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/internal/v1/care-recipients/" + id + "/care-context").with(as("ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/internal/v1/care-recipients/" + id + "/care-context").with(as("CUSTOMER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/internal/v1/care-recipients/" + id + "/care-context").with(as("SYSTEM")))
                .andExpect(status().isOk());
    }
}
