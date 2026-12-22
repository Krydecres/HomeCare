package vn.homecare.review.controller;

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
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;
import vn.homecare.review.service.ComplaintService;
import vn.homecare.review.service.DisputeService;
import vn.homecare.review.service.ModerationService;
import vn.homecare.review.service.ReputationService;
import vn.homecare.review.service.ReviewService;

/** 13_RBAC + R-35 security verification for every review-service controller. */
@WebMvcTest({ReviewController.class, ComplaintController.class, DisputeController.class, AdminModerationController.class
})
@ImportAutoConfiguration({CommonSecurityAutoConfiguration.class, CommonWebAutoConfiguration.class})
class ReviewSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    ReviewService reviewService;

    @MockitoBean
    ReputationService reputationService;

    @MockitoBean
    ComplaintService complaintService;

    @MockitoBean
    DisputeService disputeService;

    @MockitoBean
    ModerationService moderationService;

    private static RequestPostProcessor as(String... roles) {
        return jwt().authorities(java.util.Arrays.stream(roles)
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList());
    }

    @Test
    @DisplayName("TC-US-12-001-3: chưa đăng nhập không gọi được bất kỳ API review/complaint/dispute → 401")
    void anonymousRejected() throws Exception {
        mvc.perform(get("/api/v1/complaints")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/review-moderation")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-US-12-005-1: CUSTOMER, CAREGIVER, ACCOUNTANT không được ra quyết định tranh chấp → 403")
    void onlyDispatcherOrAdminResolvesDisputes() throws Exception {
        String body =
                "{\"decision\":\"FULL_REFUND\",\"refundAmountVnd\":350000,\"decisionNote\":\"Nhân viên đến trễ 50 phút\"}";
        UUID id = UUID.randomUUID();
        for (String role : new String[] {"CUSTOMER", "CAREGIVER", "ACCOUNTANT", "PARTNER_ORG", "ELDER"}) {
            mvc.perform(post("/api/v1/disputes/" + id + "/resolution")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/v1/disputes/" + id + "/resolution")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(as("DISPATCHER")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-US-12-006-1: chỉ ADMIN kiểm duyệt ẩn/giữ đánh giá")
    void onlyAdminModeratesReviews() throws Exception {
        String body = "{\"status\":\"HIDDEN\",\"reason\":\"Từ ngữ xúc phạm\"}";
        for (String role : new String[] {"CUSTOMER", "CAREGIVER", "DISPATCHER", "ACCOUNTANT"}) {
            mvc.perform(get("/api/v1/admin/review-moderation").with(as(role))).andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/admin/reviews/" + UUID.randomUUID() + "/moderation")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/v1/admin/review-moderation").with(as("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("US-15-005: kiểm tra 403 đầy đủ cho phản hồi khiếu nại, kháng nghị tranh chấp & báo cáo review")
    void allRemainingReviewEndpointsEnforce403() throws Exception {
        UUID id = UUID.randomUUID();
        String respondJson = "{\"message\":\"Em đã liên hệ lại với gia đình\"}";
        String appealJson = "{\"appealNote\":\"Xin xem xét lại bằng chứng GPS check-in\"}";
        String reportJson = "{\"reason\":\"Đánh giá sai sự thật\"}";

        for (String role : new String[] {"CUSTOMER", "ACCOUNTANT", "PARTNER_ORG", "ADMIN", "ELDER"}) {
            mvc.perform(post("/api/v1/complaints/" + id + "/responses")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(respondJson)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }

        for (String role : new String[] {"DISPATCHER", "ACCOUNTANT", "PARTNER_ORG", "ADMIN", "ELDER"}) {
            mvc.perform(post("/api/v1/disputes/" + id + "/appeal")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(appealJson)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }

        for (String role : new String[] {"CUSTOMER", "DISPATCHER", "ACCOUNTANT", "PARTNER_ORG", "ADMIN"}) {
            mvc.perform(post("/api/v1/reviews/" + id + "/report")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(reportJson)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }

        for (String role : new String[] {"CAREGIVER_PENDING", "ELDER", "ACCOUNTANT", "PARTNER_ORG"}) {
            mvc.perform(get("/api/v1/caregivers/" + id + "/reviews").with(as(role)))
                    .andExpect(status().isForbidden());
        }
    }
}
