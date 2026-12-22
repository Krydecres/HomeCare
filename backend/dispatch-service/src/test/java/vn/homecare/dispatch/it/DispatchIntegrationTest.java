package vn.homecare.dispatch.it;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "homecare.dispatch.offer-poll-delay=PT1H"
        })
@AutoConfigureMockMvc
class DispatchIntegrationTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void keys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", DispatchIntegrationTest::randomKey);
        registry.add("homecare.security.lookup-hash-key", DispatchIntegrationTest::randomKey);
    }

    private static String randomKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Autowired
    MockMvc mvc;

    @Test
    void dashboardReadsMigratedDatabaseAndRequiresDispatcherOrAdmin() throws Exception {
        var dispatcher = jwt().authorities(new SimpleGrantedAuthority("ROLE_DISPATCHER"));
        var customer = jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
        mvc.perform(get("/api/v1/dispatch/dashboard").with(customer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/dispatch/dashboard").with(dispatcher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searching").value(0))
                .andExpect(jsonPath("$.assigned").value(0));
    }
}
