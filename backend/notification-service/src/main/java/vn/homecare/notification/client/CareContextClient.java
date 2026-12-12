package vn.homecare.notification.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * customer-service (TV2) API-SV05-017 – care context of a care recipient: emergency contacts and "sống một mình" for
 * US-11-006. Contract placeholder per R-37: path and fields follow 10_API_Contract; run locally with profile "stub"
 * ({@link StubCareContextClient}) until customer-service implements it.
 */
@HttpExchange("/internal/v1/care-recipients")
public interface CareContextClient {

    @GetExchange("/{id}/care-context")
    CareContextView careContext(@PathVariable UUID id);
}
