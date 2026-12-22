package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/internal/v1/care-recipients")
public interface CareContextClient {
    @GetExchange("/{id}/care-context")
    CareContextView getCareContext(@PathVariable UUID id);
}
