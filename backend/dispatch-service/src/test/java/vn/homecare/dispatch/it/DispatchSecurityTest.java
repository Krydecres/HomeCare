package vn.homecare.dispatch.it;

import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class DispatchSecurityTest extends DispatchIntegrationTest {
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
                arguments("GET", "/api/v1/bookings/{bookingId}/suggested-caregivers"),
                arguments("POST", "/api/v1/bookings/{bookingId}/selected-caregiver"),
                arguments("GET", "/api/v1/bookings/{bookingId}/selected-caregiver/offer"),
                arguments("GET", "/api/v1/dispatch/dashboard"),
                arguments("GET", "/api/v1/dispatch-queue"),
                arguments("GET", "/api/v1/dispatch-queue/{shiftId}/candidates"),
                arguments("POST", "/api/v1/dispatch-queue/{shiftId}/assignment"),
                arguments("POST", "/internal/v1/dispatch-requests"),
                arguments("GET", "/internal/v1/dispatch-requests/{shiftId}/availability-count"),
                arguments("GET", "/api/v1/offers/me"),
                arguments("POST", "/api/v1/offers/{id}/acceptance"),
                arguments("POST", "/api/v1/offers/{id}/decline"),
                arguments("POST", "/api/v1/dispatch/recurring-bookings/{bookingId}/departure"));
    }

    @ParameterizedTest
    @MethodSource("restrictedEndpoints")
    void wrongRoleGets403(String method, String path) throws Exception {
        String uri = path.replaceAll("\\{[^/]+\\}", UUID.randomUUID().toString());
        mvc.perform(request(HttpMethod.valueOf(method), uri)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ELDER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(path))
                        .param("page", "0")
                        .param("size", "20")
                        .param("accountId", UUID.randomUUID().toString())
                        .param("bookingId", UUID.randomUUID().toString())
                        .param("caregiverId", UUID.randomUUID().toString())
                        .param("sessionId", UUID.randomUUID().toString())
                        .param("startAt", "2026-12-29T08:00:00Z")
                        .param("endAt", "2026-12-29T10:00:00Z"))
                .andExpect(status().isForbidden());
    }

    private static String body(String path) {
        if (path.endsWith("/assignment"))
            return "{\"caregiverId\":\"00000000-0000-0000-0000-000000000001\",\"reason\":\"Test\",\"caregiverAcceptedByPhone\":true}";
        if (path.endsWith("/dispatch-requests"))
            return "{\"shiftId\":\"00000000-0000-0000-0000-000000000001\",\"bookingId\":\"00000000-0000-0000-0000-000000000002\",\"serviceId\":\"00000000-0000-0000-0000-000000000003\",\"startAt\":\"2026-12-23T10:00:00Z\",\"endAt\":\"2026-12-23T12:00:00Z\",\"latitude\":13.75,\"longitude\":109.21,\"urgent\":false,\"requiresMedicalLicense\":false,\"customerAcceptsNewCaregivers\":false,\"livesAlone\":false,\"highDependency\":false}";
        return "{}";
    }
}
