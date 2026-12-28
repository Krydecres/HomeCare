package vn.homecare.caregiver.client;

import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange("/internal/v1/accounts")
public interface IdentityRoleClient {
    @PostExchange("/{id}/fraud-registration-block")
    void blockFraudRegistration(@PathVariable UUID id);

    @PostExchange("/{id}/roles")
    void grantRole(@PathVariable UUID id, @RequestBody Map<String, Object> request);

    @DeleteExchange("/{id}/roles/{role}")
    void revokeRole(@PathVariable UUID id, @PathVariable String role, @RequestParam String reason);
}
