package vn.homecare.carerecord.controller;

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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.service.CarePlanService;
import vn.homecare.carerecord.service.HealthLogService;
import vn.homecare.carerecord.service.VisitService;
import vn.homecare.carerecord.service.VitalThresholdsService;
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;

/** 13_RBAC + R-35: kiểm tra 403 Forbidden cho role không được phép gọi API care-record. */
@WebMvcTest({
    CarePlanController.class,
    CarePlanProposalController.class,
    VisitController.class,
    VisitEventController.class,
    LiveVisitController.class,
    VitalThresholdsController.class
})
@ImportAutoConfiguration({CommonSecurityAutoConfiguration.class, CommonWebAutoConfiguration.class})
class CareRecordSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    VisitService visitService;

    @MockitoBean
    HealthLogService healthLogService;

    @MockitoBean
    CarePlanService carePlanService;

    @MockitoBean
    VitalThresholdsService vitalThresholdsService;

    private static RequestPostProcessor as(String... roles) {
        return jwt().authorities(java.util.Arrays.stream(roles)
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList());
    }

    @Test
    @DisplayName("TC-RBAC: CUSTOMER gọi endpoint CAREGIVER (check-in) → 403")
    void customerCannotCheckIn() throws Exception {
        UUID shiftId = UUID.randomUUID();
        mvc.perform(post("/api/v1/shifts/{shiftId}/visit/check-in", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"shiftId\":\"" + shiftId
                                        + "\",\"checkinMethod\":\"GPS_FACE\",\"faceImageKey\":\"selfie-1\",\"deviceTime\":\"2026-12-24T01:00:00Z\"}")
                        .with(as("CUSTOMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-RBAC: CAREGIVER gọi endpoint CUSTOMER (get check-in code) → 403")
    void caregiverCannotGetCheckInCode() throws Exception {
        UUID shiftId = UUID.randomUUID();
        mvc.perform(get("/api/v1/shifts/{shiftId}/visit/check-in-code", shiftId).with(as("CAREGIVER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-RBAC: CAREGIVER gọi endpoint DISPATCHER (get live visit) → 403")
    void caregiverCannotGetLiveVisit() throws Exception {
        UUID shiftId = UUID.randomUUID();
        mvc.perform(get("/api/v1/shifts/{shiftId}/visit/live", shiftId).with(as("CAREGIVER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-RBAC: DISPATCHER gọi endpoint CAREGIVER (record vital signs) → 403")
    void dispatcherCannotRecordVitalSigns() throws Exception {
        UUID visitId = UUID.randomUUID();
        mvc.perform(post("/api/v1/visits/{visitId}/vital-signs", visitId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visitId\":\"" + visitId
                                + "\",\"vitalType\":\"BP_SYS\",\"value\":\"120\",\"unit\":\"mmHg\"}")
                        .with(as("DISPATCHER")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-RBAC: anonymous gọi check-in → 401")
    void anonymousRejected() throws Exception {
        UUID shiftId = UUID.randomUUID();
        mvc.perform(post("/api/v1/shifts/{shiftId}/visit/check-in", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shiftId\":\"" + shiftId + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    /** TC-RBAC (US-15-005): valid bodies, so the 403 comes from the role check and not from request parsing. */
    static Stream<Arguments> endpointsWithDisallowedRole() {
        return Stream.of(
                arguments(HttpMethod.GET, "/api/v1/care-recipients/{id}/care-plan", "DISPATCHER", null),
                arguments(HttpMethod.GET, "/api/v1/care-recipients/{id}/care-plan", "CAREGIVER_PENDING", null),
                arguments(
                        HttpMethod.PUT,
                        "/api/v1/care-recipients/{id}/care-plan",
                        "CAREGIVER",
                        "{\"planVersion\":1,\"status\":\"DRAFT\"}"),
                arguments(
                        HttpMethod.POST,
                        "/api/v1/care-plans/{id}/proposals",
                        "CUSTOMER",
                        "{\"careRecipientId\":\"{uuid}\",\"newPlanVersion\":2,\"proposedChanges\":\"x\"}"),
                arguments(
                        HttpMethod.POST,
                        "/api/v1/care-plans/{id}/proposals",
                        "CAREGIVER_PENDING",
                        "{\"careRecipientId\":\"{uuid}\",\"newPlanVersion\":2,\"proposedChanges\":\"x\"}"),
                arguments(
                        HttpMethod.POST, "/api/v1/shifts/{id}/visit/en-route", "CUSTOMER", "{\"shiftId\":\"{uuid}\"}"),
                arguments(
                        HttpMethod.POST, "/api/v1/shifts/{id}/visit/locations", "CUSTOMER", "{\"shiftId\":\"{uuid}\"}"),
                arguments(HttpMethod.GET, "/api/v1/shifts/{id}/visit/locations", "CAREGIVER", null),
                arguments(
                        HttpMethod.PUT,
                        "/api/v1/visits/{id}/tasks/{id}",
                        "CUSTOMER",
                        "{\"visitId\":\"{uuid}\",\"careTaskId\":\"{uuid}\",\"result\":\"DONE\"}"),
                arguments(
                        HttpMethod.POST,
                        "/api/v1/visits/{id}/medications",
                        "CUSTOMER",
                        "{\"visitId\":\"{uuid}\",\"medicationName\":\"Paracetamol\",\"dose\":\"500mg\",\"route\":\"ORAL\"}"),
                arguments(
                        HttpMethod.POST,
                        "/api/v1/visits/{id}/medications",
                        "CAREGIVER_PENDING",
                        "{\"visitId\":\"{uuid}\",\"medicationName\":\"Paracetamol\",\"dose\":\"500mg\",\"route\":\"ORAL\"}"),
                arguments(
                        HttpMethod.POST,
                        "/api/v1/visits/{id}/photos/upload-url",
                        "CUSTOMER",
                        "{\"visitId\":\"{uuid}\",\"photoKind\":\"WOUND\",\"consentRef\":\"{uuid}\"}"),
                arguments(
                        HttpMethod.POST,
                        "/api/v1/visits/{id}/notes",
                        "DISPATCHER",
                        "{\"visitId\":\"{uuid}\",\"content\":\"x\",\"isHandover\":false}"),
                arguments(HttpMethod.POST, "/api/v1/visits/{id}/check-out", "CUSTOMER", "{\"visitId\":\"{uuid}\"}"),
                arguments(
                        HttpMethod.POST,
                        "/api/v1/visits/{id}/refusal",
                        "CUSTOMER",
                        "{\"visitId\":\"{uuid}\",\"reason\":\"x\"}"),
                arguments(
                        HttpMethod.POST,
                        "/api/v1/visits/{id}/abuse-reports",
                        "DISPATCHER",
                        "{\"visitId\":\"{uuid}\",\"description\":\"x\"}"),
                arguments(
                        HttpMethod.GET,
                        "/api/v1/care-recipients/{id}/vital-thresholds?vitalType=BP_SYS",
                        "CAREGIVER",
                        null),
                arguments(
                        HttpMethod.PUT,
                        "/api/v1/care-recipients/{id}/vital-thresholds",
                        "CAREGIVER",
                        "{\"careRecipientId\":\"{uuid}\",\"vitalType\":\"BP_SYS\"}"),
                arguments(
                        HttpMethod.PUT,
                        "/api/v1/care-recipients/{id}/vital-thresholds",
                        "DISPATCHER",
                        "{\"careRecipientId\":\"{uuid}\",\"vitalType\":\"BP_SYS\"}"));
    }

    @ParameterizedTest(name = "{2} {0} {1} → 403")
    @MethodSource("endpointsWithDisallowedRole")
    void disallowedRoleIsForbidden(HttpMethod method, String path, String role, String bodyTemplate) throws Exception {
        String body = bodyTemplate != null
                ? bodyTemplate.replace("{uuid}", UUID.randomUUID().toString())
                : null;
        MockHttpServletRequestBuilder request = request(
                        method, path.replace("{id}", UUID.randomUUID().toString()))
                .contentType(MediaType.APPLICATION_JSON)
                .with(as(role));
        if (body != null) {
            request.content(body);
        }
        mvc.perform(request).andExpect(status().isForbidden());
    }
}
