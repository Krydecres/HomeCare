package vn.homecare.booking.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

/**
 * Synchronous HTTP Interface client to customer-service (NM-0251, API-SV05-017, R-07).
 */
public interface CustomerContextClient {

    @GetExchange("/internal/v1/care-recipients/{id}/care-context")
    CareContextView getCareContext(@PathVariable UUID id);
}
