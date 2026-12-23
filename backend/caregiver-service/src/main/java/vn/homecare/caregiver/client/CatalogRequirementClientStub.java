package vn.homecare.caregiver.client;

import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.homecare.caregiver.dto.response.ServiceRequirementResponse;

@Component
@Profile("stub")
public class CatalogRequirementClientStub implements CatalogRequirementClient {
    @Override
    public ServiceRequirementResponse getRequirements(UUID id) {
        throw new IllegalStateException("Catalog requirements are unavailable in the stub profile");
    }
}
