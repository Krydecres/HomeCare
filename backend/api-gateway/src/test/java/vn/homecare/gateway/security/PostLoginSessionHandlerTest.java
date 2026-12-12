package vn.homecare.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;

/** US-01-002: a user created directly in Keycloak is linked and re-authenticated once, never in a loop. */
class PostLoginSessionHandlerTest {

    @SuppressWarnings("unchecked")
    private final PostLoginSessionHandler handler = new PostLoginSessionHandler(
            mock(OAuth2AuthorizedClientRepository.class), mock(ObjectProvider.class), mock(ObjectProvider.class));

    private static OAuth2AuthenticationToken login(Map<String, Object> claims) {
        Map<String, Object> all = new java.util.HashMap<>(claims);
        all.put("sub", "kc-1");
        OidcIdToken idToken = new OidcIdToken("t", Instant.now(), Instant.now().plusSeconds(60), all);
        return new OAuth2AuthenticationToken(new DefaultOidcUser(List.of(), idToken), List.of(), "keycloak");
    }

    @Test
    @DisplayName("TC-US-01-002-7: thiếu accountId → đăng nhập lại im lặng 1 lần; lần sau về trang chủ dù vẫn thiếu")
    void reloginsOnceWhenNotLinked() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse first = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(request, first, login(Map.of()));
        assertThat(first.getRedirectedUrl()).isEqualTo("/oauth2/authorization/keycloak");

        MockHttpServletResponse second = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(request, second, login(Map.of()));
        assertThat(second.getRedirectedUrl()).isEqualTo("/");
    }

    @Test
    void linkedUserGoesHome() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(
                new MockHttpServletRequest(),
                response,
                login(Map.of("accountId", "0193f0a2-0000-7000-8000-000000000001")));
        assertThat(response.getRedirectedUrl()).isEqualTo("/");
    }
}
