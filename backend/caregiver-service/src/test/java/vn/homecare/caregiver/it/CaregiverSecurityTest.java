package vn.homecare.caregiver.it;

import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class CaregiverSecurityTest extends CaregiverIntegrationTest {
    @Test
    void accountLookupAllowsOnlyNamedSystemClients() throws Exception {
        UUID accountId = UUID.randomUUID();
        String uri = "/internal/v1/caregivers/accounts/" + accountId + "/id";
        for (String caller :
                List.of("dispatch-service", "care-record-service", "incident-service", "payment-service")) {
            mvc.perform(request(HttpMethod.GET, uri)
                            .with(jwt().jwt(j -> j.claim("azp", caller))
                                    .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM"))))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(request(HttpMethod.GET, uri)
                        .with(jwt().jwt(j -> j.claim("azp", "review-service"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void cancellationEligibilityRejectsOtherSystemClients() throws Exception {
        mvc.perform(request(
                                HttpMethod.GET,
                                "/internal/v1/caregivers/accounts/" + UUID.randomUUID() + "/receiving-eligibility")
                        .with(jwt().jwt(j -> j.claim("azp", "payment-service"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void candidateAssessmentRejectsOtherSystemClients() throws Exception {
        mvc.perform(request(HttpMethod.POST, "/internal/v1/caregivers/candidates/assess")
                        .with(jwt().jwt(j -> j.claim("azp", "booking-service"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SYSTEM")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("/internal/v1/caregivers/candidates/assess")))
                .andExpect(status().isForbidden());
    }

    @TestConfiguration
    static class SecurityOnlyMvcConfig {
        @Bean
        WebMvcConfigurer skipBodyValidationForRoleTests() {
            return new WebMvcConfigurer() {
                @Override
                public Validator getValidator() {
                    return new Validator() {
                        @Override
                        public boolean supports(Class<?> type) {
                            return true;
                        }

                        @Override
                        public void validate(Object value, Errors errors) {}
                    };
                }
            };
        }
    }

    static Stream<Arguments> restrictedEndpoints() {
        return Stream.of(
                arguments("POST", "/api/v1/admin/caregivers/{caregiverId}/suspension"),
                arguments("POST", "/api/v1/caregivers/me/cancellation-evidence"),
                arguments("GET", "/api/v1/admin/caregivers/cancellations"),
                arguments("POST", "/api/v1/admin/caregivers/cancellations/{shiftId}/waiver"),
                arguments("GET", "/internal/v1/caregivers/accounts/{accountId}/receiving-eligibility"),
                arguments("GET", "/api/v1/admin/partner-orgs"),
                arguments("POST", "/api/v1/admin/partner-orgs"),
                arguments("GET", "/api/v1/admin/partner-orgs/{id}"),
                arguments("POST", "/api/v1/admin/partner-orgs/{id}/contracts"),
                arguments("POST", "/api/v1/admin/partner-orgs/{id}/approvers"),
                arguments("POST", "/api/v1/admin/partner-orgs/{id}/status"),
                arguments("GET", "/api/v1/admin/verifications"),
                arguments("GET", "/api/v1/admin/verifications/{caregiverId}"),
                arguments("GET", "/api/v1/admin/verifications/{caregiverId}/documents/{documentId}/image"),
                arguments("POST", "/api/v1/admin/verifications/{caregiverId}/checks"),
                arguments("POST", "/api/v1/admin/verifications/{caregiverId}/license-checks"),
                arguments("POST", "/api/v1/admin/verifications/{caregiverId}/work-histories/{workHistoryId}/review"),
                arguments("POST", "/api/v1/admin/verifications/{caregiverId}/forward"),
                arguments("POST", "/api/v1/admin/verifications/{caregiverId}/reject"),
                arguments("PUT", "/api/v1/caregivers/me/availability"),
                arguments("GET", "/api/v1/caregivers/me/availability"),
                arguments("POST", "/api/v1/caregivers/me/availability-exceptions"),
                arguments("GET", "/api/v1/caregivers/me/availability-exceptions"),
                arguments("POST", "/api/v1/caregivers/me/leave-requests"),
                arguments("PUT", "/api/v1/caregivers/me/work-area"),
                arguments("POST", "/api/v1/caregivers/me/work-area/eligible-services"),
                arguments("PUT", "/api/v1/caregivers/me/urgent-availability"),
                arguments("POST", "/api/v1/caregivers/me/urgent-availability/heartbeat"),
                arguments("POST", "/api/v1/caregivers/me/appeals"),
                arguments("POST", "/api/v1/admin/caregivers/appeals/{appealId}/decision"),
                arguments("GET", "/api/v1/caregivers/me/profile"),
                arguments("PUT", "/api/v1/caregivers/me/profile"),
                arguments("POST", "/api/v1/caregivers/me/documents"),
                arguments("POST", "/api/v1/caregivers/me/work-histories/{workHistoryId}/evidence"),
                arguments("POST", "/api/v1/caregivers/me/ekyc"),
                arguments("GET", "/api/v1/caregivers/me/verification"),
                arguments("GET", "/api/v1/caregivers/{caregiverId}/public-profile"),
                arguments("GET", "/api/v1/caregivers/me/reputation"),
                arguments("POST", "/api/v1/caregivers/me/tests/{testCode}/sessions"),
                arguments("POST", "/api/v1/caregivers/me/tests/{testCode}/attempts"),
                arguments("GET", "/api/v1/caregivers/tests"),
                arguments("POST", "/api/v1/caregivers/admin/tests"),
                arguments("POST", "/internal/v1/caregivers/candidates/search"),
                arguments("POST", "/internal/v1/caregivers/candidates/assess"),
                arguments("GET", "/internal/v1/caregivers/accounts/{accountId}/id"),
                arguments("GET", "/internal/v1/caregivers/{id}/affiliation"),
                arguments("GET", "/internal/v1/partners/{partnerOrgId}/approver-accounts"),
                arguments("GET", "/api/v1/caregivers/me/interview-slots"),
                arguments("POST", "/api/v1/caregivers/me/interviews"),
                arguments("GET", "/api/v1/admin/interviews"),
                arguments("POST", "/api/v1/admin/interview-slots"),
                arguments("POST", "/api/v1/admin/interviews/{interviewId}/rubric"),
                arguments("GET", "/api/v1/partner/affiliations"),
                arguments("POST", "/api/v1/partner/affiliations/{id}/end"),
                arguments("GET", "/api/v1/partner/applications"),
                arguments("POST", "/api/v1/partner/applications/{caregiverId}/approve"),
                arguments("POST", "/api/v1/partner/applications/{caregiverId}/reject"),
                arguments("GET", "/internal/v1/partner-orgs/{id}"),
                arguments("POST", "/api/v1/caregivers/me/role-change-requests"),
                arguments("GET", "/api/v1/caregivers/me/role-change-requests"),
                arguments("GET", "/api/v1/partner/role-change-requests"),
                arguments("POST", "/api/v1/partner/role-change-requests/{id}/decision"),
                arguments("GET", "/api/v1/caregivers/training-courses"),
                arguments("GET", "/api/v1/caregivers/me/training-courses/{courseCode}"),
                arguments("POST", "/api/v1/caregivers/me/training-courses/{courseCode}/lessons/{lessonId}/completion"),
                arguments("POST", "/api/v1/caregivers/admin/training-courses"));
    }

    @ParameterizedTest
    @MethodSource("restrictedEndpoints")
    void wrongRoleGets403(String method, String path) throws Exception {
        String uri = path.replaceAll("\\{[^/]+\\}", UUID.randomUUID().toString());
        if (path.endsWith("/me/documents")
                || path.endsWith("/evidence")
                || path.endsWith("/cancellation-evidence")
                || path.endsWith("/license-checks")) {
            mvc.perform(multipart(uri)
                            .file(new MockMultipartFile("file", "test.pdf", "application/pdf", new byte[] {1}))
                            .file(new MockMultipartFile("evidence", "lookup.png", "image/png", new byte[] {1}))
                            .file(new MockMultipartFile("docType", "", "text/plain", "PRACTICE_LICENSE".getBytes()))
                            .file(new MockMultipartFile("evidenceType", "", "text/plain", "LABOR_CONTRACT".getBytes()))
                            .file(new MockMultipartFile("source", "", "text/plain", "https://example.org".getBytes()))
                            .file(new MockMultipartFile("result", "", "text/plain", "MATCHED".getBytes()))
                            .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ELDER"))))
                    .andExpect(status().isForbidden());
            return;
        }
        mvc.perform(request(HttpMethod.valueOf(method), uri)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ELDER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(path))
                        .param("page", "0")
                        .param("size", "20")
                        .param("status", "PENDING")
                        .param("accountId", UUID.randomUUID().toString())
                        .param("bookingId", UUID.randomUUID().toString())
                        .param("caregiverId", UUID.randomUUID().toString())
                        .param("sessionId", UUID.randomUUID().toString())
                        .param("side", "front")
                        .param("expires", "4102444800")
                        .param("signature", "invalid"))
                .andExpect(status().isForbidden());
    }

    private static String body(String path) {
        if (path.endsWith("/suspension"))
            return "{\"reasonCode\":\"FRAUD\",\"reason\":\"Test\",\"suspendedUntil\":\"2099-01-01T00:00:00Z\",\"revokePermanently\":false,\"paymentDispute\":false}";
        if (path.endsWith("/contracts")) return "{\"hospitalShareBps\":100,\"effectiveFrom\":\"2026-12-22\"}";
        if (path.endsWith("/leave-requests"))
            return "{\"fromAt\":\"2026-12-23T10:00:00Z\",\"toAt\":\"2026-12-23T12:00:00Z\",\"reason\":\"Test\",\"confirmShiftTransfer\":true}";
        if (path.endsWith("/work-area"))
            return "{\"latitude\":13.75,\"longitude\":109.21,\"radiusKm\":5,\"serviceIds\":[]}";
        if (path.endsWith("/eligible-services")) return "{\"serviceIds\":[]}";
        if (path.endsWith("/urgent-availability")) return "{\"enabled\":false,\"latitude\":13.75,\"longitude\":109.21}";
        if (path.endsWith("/urgent-availability/heartbeat"))
            return "{\"enabled\":false,\"latitude\":13.75,\"longitude\":109.21}";
        if (path.endsWith("/decision")) return "{\"approved\":false,\"note\":\"Test\",\"reason\":\"Test\"}";
        if (path.endsWith("/admin/tests"))
            return "{\"testCode\":\"TEST\",\"questions\":[{}],\"passingScore\":80,\"timeLimitMinutes\":30}";
        if (path.endsWith("/candidates/search") || path.endsWith("/candidates/assess"))
            return "{\"shiftId\":\"00000000-0000-0000-0000-000000000001\",\"serviceId\":\"00000000-0000-0000-0000-000000000002\",\"startAt\":\"2026-12-23T10:00:00Z\",\"endAt\":\"2026-12-23T12:00:00Z\",\"latitude\":13.75,\"longitude\":109.21,\"radiusKm\":5,\"limit\":10,\"urgent\":false,\"requiresMedicalLicense\":false,\"probationAllowed\":true}";
        if (path.endsWith("/rubric"))
            return "{\"communicationScore\":3,\"ethicsScore\":3,\"scenarioScore\":3,\"professionalSkillScore\":3,\"outcome\":\"PASS\"}";
        if (path.endsWith("/end"))
            return "{\"reason\":\"Test\",\"caregiverRequested\":false,\"confirmFutureShiftImpact\":true}";
        return "{}";
    }
}
