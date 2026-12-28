package vn.homecare.caregiver.client;

import java.util.Map;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("stub")
public class IdentityRoleClientStub implements IdentityRoleClient {
    @Override
    public void blockFraudRegistration(UUID id) {}

    @Override
    public void grantRole(UUID id, Map<String, Object> request) {}

    @Override
    public void revokeRole(UUID id, String role, String reason) {}
}
