package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import vn.homecare.dispatch.dto.response.ServiceRequirementResponse;

@HttpExchange("/internal/v1/services")
public interface CatalogRequirementClient {
    @GetExchange("/{id}/requirements")
    ServiceRequirementResponse getRequirements(@PathVariable UUID id);
}
