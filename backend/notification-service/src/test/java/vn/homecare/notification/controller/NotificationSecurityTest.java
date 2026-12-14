package vn.homecare.notification.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;
import vn.homecare.notification.service.BroadcastService;
import vn.homecare.notification.service.ConversationService;
import vn.homecare.notification.service.EmergencyLinkService;
import vn.homecare.notification.service.NotificationService;
import vn.homecare.notification.service.PreferenceService;
import vn.homecare.notification.service.TemplateService;
import vn.homecare.notification.service.WebPushKeyService;

/** 13_RBAC for notification-service (R-35): 403 for roles not allowed, 401 anonymous, the public emergency link. */
@WebMvcTest({
    NotificationController.class,
    NotificationPreferenceController.class,
    ConversationController.class,
    MaskedCallController.class,
    AdminTemplateController.class,
    BroadcastController.class,
    EmergencyLinkController.class
})
@ImportAutoConfiguration({CommonSecurityAutoConfiguration.class, CommonWebAutoConfiguration.class})
@TestPropertySource(properties = "homecare.security.public-endpoints[0]=GET /api/v1/emergency-links/*")
class NotificationSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    NotificationService notificationService;

    @MockitoBean
    WebPushKeyService webPushKeyService;

    @MockitoBean
    PreferenceService preferenceService;

    @MockitoBean
    ConversationService conversationService;

    @MockitoBean
    TemplateService templateService;

    @MockitoBean
    BroadcastService broadcastService;

    @MockitoBean
    EmergencyLinkService emergencyLinkService;

    private static RequestPostProcessor as(String... roles) {
        return jwt().jwt(j -> j.claim("accountId", UUID.randomUUID().toString()))
                .authorities(Arrays.stream(roles)
                        .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                        .toList());
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    @DisplayName("TC-US-11-005-2 / TC-US-13-007-1: mẫu thông báo và broadcast chỉ ADMIN (403 cho vai trò khác)")
    void adminOnly() throws Exception {
        String template = "{\"channel\":\"IN_APP\",\"language\":\"vi\",\"titleTemplate\":\"a\",\"bodyTemplate\":\"b\"}";
        String broadcast = "{\"title\":\"a\",\"body\":\"b\",\"roles\":[\"CAREGIVER\"]}";
        for (String role : new String[] {"CUSTOMER", "CAREGIVER", "DISPATCHER", "ACCOUNTANT", "PARTNER_ORG"}) {
            mvc.perform(get("/api/v1/admin/notification-templates").with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(put("/api/v1/admin/notification-templates/SOS"), template)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/admin/broadcasts"), broadcast).with(as(role)))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(json(post("/api/v1/admin/broadcasts"), broadcast).with(as("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-US-11-003-4: chỉ khách/nhân viên gửi tin & ảnh, gọi ẩn số; nội bộ chỉ đọc; kế toán/bệnh viện 403")
    void conversationRoles() throws Exception {
        UUID shift = UUID.randomUUID();
        String message = "{\"content\":\"xin chào\"}";
        MockMultipartFile file = new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[] {1});
        for (String role : new String[] {"DISPATCHER", "ADMIN", "ACCOUNTANT", "PARTNER_ORG"}) {
            mvc.perform(json(post("/api/v1/conversations/" + shift + "/messages"), message)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(multipart("/api/v1/conversations/" + shift + "/attachments")
                            .file(file)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/masked-calls"), "{\"shiftId\":\"" + shift + "\"}")
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }
        for (String role : new String[] {"ACCOUNTANT", "PARTNER_ORG"}) {
            mvc.perform(get("/api/v1/conversations/" + shift + "/messages").with(as(role)))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(json(post("/api/v1/conversations/" + shift + "/messages"), message)
                        .with(as("CUSTOMER")))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/conversations/" + shift + "/messages").with(as("DISPATCHER")))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousGets401ExceptEmergencyLink() throws Exception {
        mvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/notification-preferences")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/emergency-links/abcdefghijklmnopqrstuvwxyz012345"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/emergency-links/bad!")).andExpect(status().isBadRequest());
    }

    @Test
    void everyRoleReadsOwnNotifications() throws Exception {
        for (String role : new String[] {"CUSTOMER", "CAREGIVER", "DISPATCHER", "ADMIN", "ACCOUNTANT", "PARTNER_ORG"}) {
            mvc.perform(get("/api/v1/notifications/unread-count").with(as(role)))
                    .andExpect(status().isOk());
        }
    }
}
