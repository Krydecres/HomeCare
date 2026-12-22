package vn.homecare.carerecord.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.service.HealthLogService;
import vn.homecare.carerecord.service.VisitService;
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;

/** 13_RBAC + R-35: kiểm tra 403 Forbidden cho role không được phép gọi API care-record. */
@WebMvcTest({VisitController.class, VisitEventController.class, LiveVisitController.class})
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
                        .content("{\"shiftId\":\"" + shiftId + "\",\"checkinMethod\":\"GPS_FACE\"}")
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
                        .content("{\"visitId\":\"" + visitId + "\",\"vitalType\":\"BP_SYS\"}")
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
}
