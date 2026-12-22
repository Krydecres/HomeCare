package vn.homecare.incident.controller;

import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;
import vn.homecare.incident.service.IncidentService;
import vn.homecare.incident.service.WelfareCheckService;

/** 13_RBAC + R-35: kiểm tra 403 Forbidden cho role không được phép gọi API incident. */
@WebMvcTest({IncidentController.class, WelfareCheckController.class, IncidentBoardController.class})
@ImportAutoConfiguration({CommonSecurityAutoConfiguration.class, CommonWebAutoConfiguration.class})
class IncidentSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    IncidentService incidentService;

    @MockitoBean
    WelfareCheckService welfareCheckService;

    private static RequestPostProcessor as(String... roles) {
        return jwt().authorities(java.util.Arrays.stream(roles)
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList());
    }

    @Test
    @DisplayName("TC-RBAC: CUSTOMER gọi endpoint DISPATCHER (start welfare check) → 403")
    void customerCannotStartWelfareCheck() throws Exception {
        mvc.perform(post("/api/v1/welfare-checks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"careRecipientId\":\"" + UUID.randomUUID() + "\",\"reason\":\"test\"}")
                        .with(as("CUSTOMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-RBAC: DISPATCHER gọi endpoint CAREGIVER (raise SOS) → 403")
    void dispatcherCannotRaiseSos() throws Exception {
        mvc.perform(post("/api/v1/sos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"incidentType\":\"SOS\",\"priority\":\"P1\",\"silent\":false,\"atHospital\":false}")
                        .with(as("DISPATCHER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-RBAC: CAREGIVER gọi endpoint DISPATCHER (search incidents) → 403")
    void caregiverCannotSearchIncidents() throws Exception {
        mvc.perform(get("/api/v1/incidents").with(as("CAREGIVER"))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-RBAC: anonymous gọi SOS → 401")
    void anonymousRejected() throws Exception {
        mvc.perform(post("/api/v1/sos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"incidentType\":\"SOS\",\"priority\":\"P1\",\"silent\":false,\"atHospital\":false}"))
                .andExpect(status().isUnauthorized());
    }

    /** TC-RBAC (US-15-005): valid bodies, so the 403 comes from the role check and not from request parsing. */
    static Stream<Arguments> endpointsWithDisallowedRole() {
        return Stream.of(
                arguments(HttpMethod.GET, "/api/v1/incidents/{id}", "CUSTOMER", "{}"),
                arguments(
                        HttpMethod.POST,
                        "/api/v1/incidents/{id}/actions",
                        "CAREGIVER",
                        "{\"actionType\":\"CALL_115\"}"),
                arguments(HttpMethod.POST, "/api/v1/incidents/{id}/actions", "ADMIN", "{\"actionType\":\"CALL_115\"}"),
                arguments(HttpMethod.POST, "/api/v1/incidents/{id}/closure", "CUSTOMER", "{\"resolutionNote\":\"x\"}"),
                arguments(HttpMethod.POST, "/api/v1/incidents/{id}/closure", "ADMIN", "{\"resolutionNote\":\"x\"}"),
                arguments(HttpMethod.GET, "/api/v1/incidents/{id}/report", "CAREGIVER", "{}"),
                arguments(HttpMethod.GET, "/api/v1/incidents/{id}/report", "CUSTOMER", "{}"));
    }

    @ParameterizedTest(name = "{2} {0} {1} → 403")
    @MethodSource("endpointsWithDisallowedRole")
    void disallowedRoleIsForbidden(HttpMethod method, String path, String role, String body) throws Exception {
        mvc.perform(request(method, path.replace("{id}", UUID.randomUUID().toString()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(as(role)))
                .andExpect(status().isForbidden());
    }
}
