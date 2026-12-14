package vn.homecare.gateway.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequestFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.web.client.RestClient;

/**
 * Runs once after every OIDC login (US-01-002, US-01-006, API-SV04-022):
 *
 * <ol>
 *   <li>tells identity-service about the new SSO session (browser/device list, "đăng nhập mới" alert) with the user's own
 *       access token – identity also links an account created directly in Keycloak (dev users, bootstrap admin) and
 *       stores its {@code accountId} on the Keycloak user;
 *   <li>if the ID token had no {@code accountId} yet, re-authenticates silently once (Keycloak SSO cookie, no prompt)
 *       so the session and every token carry it – notification/report APIs and the ws-ticket need it.
 * </ol>
 *
 * A failure of identity-service never blocks the login. Security core (R-35) – owner TV1.
 */
public class PostLoginSessionHandler implements AuthenticationSuccessHandler {

    static final String RELOGIN_DONE = PostLoginSessionHandler.class.getName() + ".relogin";
    private static final Logger log = LoggerFactory.getLogger(PostLoginSessionHandler.class);

    private final OAuth2AuthorizedClientRepository authorizedClients;
    private final ObjectProvider<LoadBalancerClient> loadBalancer;
    private final ObjectProvider<LoadBalancerRequestFactory> requestFactory;

    public PostLoginSessionHandler(
            OAuth2AuthorizedClientRepository authorizedClients,
            ObjectProvider<LoadBalancerClient> loadBalancer,
            ObjectProvider<LoadBalancerRequestFactory> requestFactory) {
        this.authorizedClients = authorizedClients;
        this.loadBalancer = loadBalancer;
        this.requestFactory = requestFactory;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        registerSession(request, authentication);
        HttpSession session = request.getSession();
        boolean linked =
                authentication.getPrincipal() instanceof OidcUser user && user.getClaimAsString("accountId") != null;
        if (!linked && session.getAttribute(RELOGIN_DONE) == null) {
            session.setAttribute(RELOGIN_DONE, Boolean.TRUE);
            response.sendRedirect("/oauth2/authorization/keycloak");
            return;
        }
        session.removeAttribute(RELOGIN_DONE);
        response.sendRedirect("/");
    }

    private void registerSession(HttpServletRequest request, Authentication authentication) {
        LoadBalancerClient lb = loadBalancer.getIfAvailable();
        LoadBalancerRequestFactory factory = requestFactory.getIfAvailable();
        if (lb == null || factory == null || !(authentication instanceof OAuth2AuthenticationToken token)) {
            return;
        }
        OAuth2AuthorizedClient client = authorizedClients.loadAuthorizedClient(
                token.getAuthorizedClientRegistrationId(), authentication, request);
        if (client == null) {
            return;
        }
        try {
            RestClient.builder()
                    .baseUrl("http://identity-service")
                    .requestInterceptor(new LoadBalancerInterceptor(lb, factory))
                    .build()
                    .post()
                    .uri("/api/v1/accounts/me/sessions/current")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + client.getAccessToken().getTokenValue())
                    .header(HttpHeaders.USER_AGENT, String.valueOf(request.getHeader(HttpHeaders.USER_AGENT)))
                    .header("X-Forwarded-For", request.getRemoteAddr())
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            log.warn(
                    "Could not register the login session in identity-service: {}",
                    e.getClass().getSimpleName());
        }
    }
}
