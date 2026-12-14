package vn.homecare.report.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;
import vn.homecare.report.service.AuditLogService;
import vn.homecare.report.service.DashboardService;
import vn.homecare.report.service.PerformanceReportService;
import vn.homecare.report.service.StaffingGapService;

/** 13_RBAC: every report/audit endpoint is ADMIN only (403 for others, 401 anonymous) – R-35. */
@WebMvcTest({
    AdminDashboardController.class,
    StaffingReportController.class,
    PerformanceReportController.class,
    AuditLogController.class
})
@ImportAutoConfiguration({CommonSecurityAutoConfiguration.class, CommonWebAutoConfiguration.class})
class ReportSecurityTest {

    private static final String[] ENDPOINTS = {
        "/api/v1/admin/dashboard",
        "/api/v1/admin/reports/staffing-gaps",
        "/api/v1/admin/reports/caregiver-performance",
        "/api/v1/admin/reports/caregiver-performance/export",
        "/api/v1/admin/audit-logs",
        "/api/v1/admin/audit-logs/export"
    };

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    DashboardService dashboardService;

    @MockitoBean
    StaffingGapService staffingGapService;

    @MockitoBean
    PerformanceReportService performanceReportService;

    @MockitoBean
    AuditLogService auditLogService;

    private static RequestPostProcessor as(String... roles) {
        return jwt().authorities(Arrays.stream(roles)
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList());
    }

    @Test
    @DisplayName("TC-US-13-004-3: vai trò không phải ADMIN xem báo cáo / audit log → 403")
    void nonAdminIsForbidden() throws Exception {
        for (String endpoint : ENDPOINTS) {
            for (String role : new String[] {"CUSTOMER", "CAREGIVER", "DISPATCHER", "ACCOUNTANT", "PARTNER_ORG"}) {
                mvc.perform(get(endpoint).with(as(role))).andExpect(status().isForbidden());
            }
        }
    }

    @Test
    void anonymousIsUnauthorized() throws Exception {
        for (String endpoint : ENDPOINTS) {
            mvc.perform(get(endpoint)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void adminCanRead() throws Exception {
        mvc.perform(get("/api/v1/admin/dashboard").with(as("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/audit-logs").with(as("ADMIN")).param("action", "bad action"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-US-13-004-4: không có API ghi/xóa audit log (append-only)")
    void auditLogHasNoWriteEndpoint() throws Exception {
        mvc.perform(post("/api/v1/admin/audit-logs").with(as("ADMIN"))).andExpect(status().isMethodNotAllowed());
    }
}
