package vn.homecare.identity.config;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.support.TransactionTemplate;
import vn.homecare.common.security.LookupHasher;
import vn.homecare.identity.entity.Account;
import vn.homecare.identity.entity.AccountRole;
import vn.homecare.identity.entity.AppRole;
import vn.homecare.identity.repository.AccountRepository;
import vn.homecare.identity.repository.AccountRoleRepository;

/**
 * Idempotent demo account seeder covering all 8 RBAC roles (US-15-009, profile {@code demo} only; fake data).
 */
@Configuration
@Profile("demo")
public class IdentityDemoConfig {

    private record DemoAccountSpec(
            UUID id, String keycloakUserId, String phone, String email, String displayName, AppRole role, UUID orgId) {}

    private static final UUID DEMO_PARTNER_ORG_ID = UUID.fromString("0193f0a2-0000-7000-8000-00000000a001");

    @Bean
    ApplicationRunner seedIdentityDemoData(
            AccountRepository accountRepository,
            AccountRoleRepository roleRepository,
            LookupHasher lookupHasher,
            TransactionTemplate txTemplate) {
        return args -> txTemplate.executeWithoutResult(status -> {
            Instant now = Instant.parse("2026-12-12T00:00:00Z");
            List<DemoAccountSpec> specs = List.of(
                    new DemoAccountSpec(
                            UUID.fromString("11110000-0000-7000-8000-000000000001"),
                            "demo-kc-customer",
                            "0900000001",
                            "demo.customer@homecare.test",
                            "Nguyễn Thị Khách (Demo)",
                            AppRole.CUSTOMER,
                            null),
                    new DemoAccountSpec(
                            UUID.fromString("11110000-0000-7000-8000-000000000002"),
                            "demo-kc-elder",
                            "0900000002",
                            "demo.elder@homecare.test",
                            "Ông Trần Văn Cao Tuổi (Demo)",
                            AppRole.ELDER,
                            null),
                    new DemoAccountSpec(
                            UUID.fromString("11110000-0000-7000-8000-000000000003"),
                            "demo-kc-caregiver-pending",
                            "0900000003",
                            "demo.pending@homecare.test",
                            "Lê Thị Chờ Duyệt (Demo)",
                            AppRole.CAREGIVER_PENDING,
                            null),
                    new DemoAccountSpec(
                            UUID.fromString("11110000-0000-7000-8000-000000000004"),
                            "demo-kc-caregiver",
                            "0900000004",
                            "demo.caregiver@homecare.test",
                            "Phạm Thị Điều Dưỡng (Demo)",
                            AppRole.CAREGIVER,
                            DEMO_PARTNER_ORG_ID),
                    new DemoAccountSpec(
                            UUID.fromString("11110000-0000-7000-8000-000000000005"),
                            "demo-kc-dispatcher",
                            "0900000005",
                            "demo.dispatcher@homecare.test",
                            "Trần Điều Phối (Demo)",
                            AppRole.DISPATCHER,
                            null),
                    new DemoAccountSpec(
                            UUID.fromString("11110000-0000-7000-8000-000000000006"),
                            "demo-kc-admin",
                            "0900000006",
                            "demo.admin@homecare.test",
                            "Quản Trị Viên (Demo)",
                            AppRole.ADMIN,
                            null),
                    new DemoAccountSpec(
                            UUID.fromString("11110000-0000-7000-8000-000000000007"),
                            "demo-kc-accountant",
                            "0900000007",
                            "demo.accountant@homecare.test",
                            "Võ Kế Toán (Demo)",
                            AppRole.ACCOUNTANT,
                            null),
                    new DemoAccountSpec(
                            UUID.fromString("11110000-0000-7000-8000-000000000008"),
                            "demo-kc-partner",
                            "0900000008",
                            "demo.partner@homecare.test",
                            "Bệnh viện Đối Tác (Demo)",
                            AppRole.PARTNER_ORG,
                            DEMO_PARTNER_ORG_ID));

            for (DemoAccountSpec spec : specs) {
                Account account = accountRepository
                        .findById(spec.id())
                        .orElseGet(() -> accountRepository.save(new Account(
                                spec.id(),
                                spec.keycloakUserId(),
                                spec.phone(),
                                lookupHasher.hash(spec.phone()),
                                spec.email(),
                                lookupHasher.hash(spec.email()),
                                spec.displayName(),
                                spec.id())));
                if (roleRepository
                        .findByAccountIdAndRoleAndRevokedAtIsNull(account.getId(), spec.role())
                        .isEmpty()) {
                    roleRepository.save(new AccountRole(account.getId(), spec.role(), spec.orgId(), spec.id(), now));
                }
            }
        });
    }
}
