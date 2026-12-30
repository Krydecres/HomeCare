package vn.homecare.gateway.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.client.ClientAuthorizationRequiredException;

class SessionTokenExceptionHandlerTest {

    @Test
    @DisplayName("TC-US-15-003-11: phiên không còn token dùng được → 401 SESSION_EXPIRED và hủy phiên")
    void lostTokenEndsTheSession() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/bookings");
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);

        var problem = new SessionTokenExceptionHandler()
                .handleLostToken(new ClientAuthorizationRequiredException("keycloak"), request);

        assertThat(problem.getStatus()).isEqualTo(401);
        assertThat(problem.getProperties()).containsEntry("errorCode", "SESSION_EXPIRED");
        assertThat(session.isInvalid()).isTrue();
    }
}
