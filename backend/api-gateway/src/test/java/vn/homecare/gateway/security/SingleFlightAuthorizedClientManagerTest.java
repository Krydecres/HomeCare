package vn.homecare.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.AuthenticatedPrincipalOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;

class SingleFlightAuthorizedClientManagerTest {

    private static final ClientRegistration KEYCLOAK = ClientRegistration.withRegistrationId("keycloak")
            .clientId("homecare-bff")
            .clientSecret("test")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
            .authorizationUri("http://keycloak.test/auth")
            .tokenUri("http://keycloak.test/token")
            .build();

    private final AtomicInteger refreshes = new AtomicInteger();

    private static OAuth2AuthorizedClient client(String name, int version, Instant expiresAt) {
        return new OAuth2AuthorizedClient(
                KEYCLOAK,
                name,
                new OAuth2AccessToken(
                        OAuth2AccessToken.TokenType.BEARER,
                        "access-" + version,
                        expiresAt.minusSeconds(300),
                        expiresAt),
                new OAuth2RefreshToken("refresh-" + version, expiresAt.minusSeconds(300)));
    }

    /** Like Keycloak with refreshTokenMaxReuse = 0: the second use of a refresh token is rejected. */
    private DefaultOAuth2AuthorizedClientManager managerWithOneTimeRefreshTokens(TestingAuthenticationToken user) {
        var registrations = new InMemoryClientRegistrationRepository(KEYCLOAK);
        var service = new InMemoryOAuth2AuthorizedClientService(registrations);
        service.saveAuthorizedClient(client(user.getName(), 0, Instant.now().minusSeconds(5)), user);
        var manager = new DefaultOAuth2AuthorizedClientManager(
                registrations, new AuthenticatedPrincipalOAuth2AuthorizedClientRepository(service));
        Set<String> used = ConcurrentHashMap.newKeySet();
        manager.setAuthorizedClientProvider(context -> {
            OAuth2AuthorizedClient current = context.getAuthorizedClient();
            if (current.getAccessToken().getExpiresAt().isAfter(Instant.now())) {
                return null;
            }
            if (!used.add(current.getRefreshToken().getTokenValue())) {
                throw new ClientAuthorizationException(new OAuth2Error("invalid_grant"), "keycloak");
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return client(
                    user.getName(), refreshes.incrementAndGet(), Instant.now().plusSeconds(300));
        });
        return manager;
    }

    @Test
    @DisplayName("TC-US-15-003-10: nhiều request cùng lúc khi token hết hạn → chỉ làm mới 1 lần, tất cả nhận token mới")
    void concurrentRequestsRefreshOnce() throws Exception {
        var user = new TestingAuthenticationToken("user-1", "n/a", "ROLE_CUSTOMER");
        var manager = new SingleFlightAuthorizedClientManager(managerWithOneTimeRefreshTokens(user));
        int calls = 12;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> results = new ArrayList<>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < calls; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    return manager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId("keycloak")
                                    .principal(user)
                                    .attribute(
                                            jakarta.servlet.http.HttpServletRequest.class.getName(),
                                            new MockHttpServletRequest())
                                    .attribute(
                                            jakarta.servlet.http.HttpServletResponse.class.getName(),
                                            new MockHttpServletResponse())
                                    .build())
                            .getAccessToken()
                            .getTokenValue();
                }));
            }
            start.countDown();
            for (Future<String> result : results) {
                assertThat(result.get()).isEqualTo("access-1");
            }
        }
        assertThat(refreshes).hasValue(1);
    }
}
