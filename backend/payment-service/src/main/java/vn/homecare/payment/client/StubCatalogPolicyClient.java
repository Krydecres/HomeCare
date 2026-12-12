package vn.homecare.payment.client;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** R-37 local stub for catalog-service active policy (API-SV07-018, OQ-005). */
@Component
@Profile("stub")
public class StubCatalogPolicyClient implements CatalogPolicyClient {

    @Override
    public PolicyVersionView getActivePolicy() {
        return new PolicyVersionView(
                UUID.randomUUID(),
                2,
                Map.of("gt24hRefundPct", 100, "h4to24RefundPct", 70, "lt4hRefundPct", 50),
                Map.of("C1", 2500, "C2", 2200, "C3", 2000, "C4", 1800, "C5", 1500),
                500,
                10_000L,
                100_000L,
                24,
                Map.of(),
                Instant.now(),
                "ACTIVE",
                "stub",
                "Default OQ-005 / OQ-041 policy stub",
                Instant.now());
    }
}
