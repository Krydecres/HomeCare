package vn.homecare.caregiver.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import vn.homecare.caregiver.dto.response.ServiceRequirementResponse;

/** API-SV07-019: catalog owns service eligibility rules. */
@HttpExchange("/internal/v1/services")
public interface CatalogRequirementClient {
    @GetExchange("/{id}/requirements")
    ServiceRequirementResponse getRequirements(@PathVariable UUID id);
}
