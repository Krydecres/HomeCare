package vn.homecare.gateway.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import vn.homecare.common.security.WsTicketCodec;
import vn.homecare.gateway.config.CsrfConfig;
import vn.homecare.gateway.config.GatewaySecurityConfig;
import vn.homecare.gateway.config.WsTicketConfig;
import vn.homecare.gateway.security.KeycloakLogoutHandler;

/** OQ-042: the ws-ticket is only for a logged-in, linked account and carries its realm roles. Security test – TV1. */
@WebMvcTest(WsTicketController.class)
@Import({GatewaySecurityConfig.class, CsrfConfig.class, KeycloakLogoutHandler.class, WsTicketConfig.class})
@TestPropertySource(
        properties = {
            "spring.security.oauth2.client.registration.keycloak.client-id=homecare-bff",
            "spring.security.oauth2.client.registration.keycloak.client-secret=test-only",
            "spring.security.oauth2.client.registration.keycloak.authorization-grant-type=authorization_code",
            "spring.security.oauth2.client.registration.keycloak.redirect-uri={baseUrl}/login/oauth2/code/{registrationId}",
            "spring.security.oauth2.client.registration.keycloak.scope=openid",
            "spring.security.oauth2.client.provider.keycloak.authorization-uri=http://kc.test/auth",
            "spring.security.oauth2.client.provider.keycloak.token-uri=http://kc.test/token",
            "spring.security.oauth2.client.provider.keycloak.jwk-set-uri=http://kc.test/certs",
            "homecare.security.jwt.issuer=http://kc.test/realms/homecare",
            "springdoc.api-docs.enabled=false"
        })
class WsTicketControllerTest {

    /** Random per run: no key-like literal in the repo (secret scanners, R-17). */
    @DynamicPropertySource
    static void secret(DynamicPropertyRegistry registry) {
        byte[] key = new byte[32];
        new java.security.SecureRandom().nextBytes(key);
        registry.add(
                "homecare.security.ws-ticket-secret",
                () -> java.util.Base64.getEncoder().encodeToString(key));
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    WsTicketCodec codec;

    @Test
    @DisplayName(
            "TC-US-15-003-13: chưa đăng nhập xin vé ws → 401; đã đăng nhập → vé 60 s, no-store, đúng account + role")
    void issuesTicketForSession() throws Exception {
        mvc.perform(get("/api/v1/me/ws-ticket")).andExpect(status().isUnauthorized());

        String accountId = UUID.randomUUID().toString();
        String body = mvc.perform(get("/api/v1/me/ws-ticket")
                        .with(oidcLogin()
                                .idToken(t -> t.claim("accountId", accountId).claim("roles", List.of("CUSTOMER")))))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.expiresInSeconds").value(60))
                .andReturn()
                .getResponse()
                .getContentAsString();

        WsTicketCodec.WsTicketClaims claims = codec.verify(JsonPath.read(body, "$.ticket"));
        assertThat(claims.accountId()).isEqualTo(accountId);
        assertThat(claims.roles()).contains("CUSTOMER");
    }

    @Test
    void unlinkedAccountGets403() throws Exception {
        mvc.perform(get("/api/v1/me/ws-ticket").with(oidcLogin()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_NOT_LINKED"));
    }
}
