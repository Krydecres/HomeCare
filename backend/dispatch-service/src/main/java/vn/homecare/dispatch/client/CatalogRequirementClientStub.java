package vn.homecare.dispatch.client;

import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.homecare.dispatch.dto.response.ServiceRequirementResponse;

@Component
@Profile("stub")
public class CatalogRequirementClientStub implements CatalogRequirementClient {
    @Override
    public ServiceRequirementResponse getRequirements(UUID id) {
        return new ServiceRequirementResponse(id, "HOME_CARE", false, "C1", List.of(), 12, true);
    }
}
