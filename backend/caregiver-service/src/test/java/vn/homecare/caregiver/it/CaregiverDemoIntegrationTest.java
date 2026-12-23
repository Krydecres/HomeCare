package vn.homecare.caregiver.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import vn.homecare.caregiver.config.CaregiverDemoConfig;
import vn.homecare.caregiver.dto.response.AffiliationContractResponse;
import vn.homecare.caregiver.service.PartnerOrganizationService;

/**
 * Verifies US-15-009 {@code @Profile("demo")} caregiver seeding (verified multi-level caregivers C1..C4 + partner
 * hospitals + affiliation contract) against real PostGIS PostgreSQL.
 */
@Testcontainers
@ActiveProfiles("demo")
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration,filesystem:src/main/resources/db/demo",
            "spring.rabbitmq.listener.simple.auto-startup=false",
            "homecare.storage.access-key-id=test-only",
            "homecare.storage.secret-access-key=test-only",
            "homecare.outbox.poll-interval=PT1H"
        })
class CaregiverDemoIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
                    DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"))
            .withInitScript("db/test/postgis.sql");

    @DynamicPropertySource
    static void keys(DynamicPropertyRegistry registry) {
        registry.add("homecare.security.encryption-key", CaregiverDemoIntegrationTest::randomKey);
        registry.add("homecare.security.lookup-hash-key", CaregiverDemoIntegrationTest::randomKey);
    }

    private static String randomKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PartnerOrganizationService partnerOrganizationService;

    @Test
    @DisplayName("TC-US-15-009-CAREGIVER: demo profile seeds 4 verified caregivers (C1..C4) & 2 partner hospitals")
    void demoProfileSeedsVerifiedCaregiversAcrossLevels() {
        Integer caregiverCount =
                jdbc.queryForObject("SELECT count(*) FROM caregiver.caregivers WHERE status = 'ACTIVE'", Integer.class);
        Integer levelCount = jdbc.queryForObject(
                "SELECT count(DISTINCT level) FROM caregiver.caregivers WHERE status = 'ACTIVE'", Integer.class);
        Integer partnerCount = jdbc.queryForObject(
                "SELECT count(*) FROM caregiver.partner_organizations WHERE status = 'ACTIVE'", Integer.class);

        assertThat(caregiverCount).isGreaterThanOrEqualTo(4);
        assertThat(levelCount).isGreaterThanOrEqualTo(4);
        assertThat(partnerCount).isGreaterThanOrEqualTo(2);

        AffiliationContractResponse affiliation =
                partnerOrganizationService.affiliationContract(CaregiverDemoConfig.DEMO_CAREGIVER_C3_ID);
        assertThat(affiliation.caregiverAccountId()).isEqualTo(CaregiverDemoConfig.DEMO_CAREGIVER_C3_ACCOUNT_ID);
        assertThat(affiliation.caregiverLevel()).isEqualTo("C3");
        assertThat(affiliation.partnerOrgId()).isEqualTo(CaregiverDemoConfig.DEMO_PARTNER_ORG_1_ID);
        assertThat(affiliation.partnerShareBps()).isEqualTo(500);
        assertThat(affiliation.ekycVerified()).isTrue();
        assertThat(affiliation.fraudSuspended()).isFalse();
    }
}
