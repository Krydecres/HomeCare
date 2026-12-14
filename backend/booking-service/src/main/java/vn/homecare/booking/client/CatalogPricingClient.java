package vn.homecare.booking.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.PostExchange;

/**
 * Synchronous HTTP Interface client to catalog-service (NM-0251, API-SV07-017 → 019, R-07).
 */
public interface CatalogPricingClient {

    @PostExchange("/internal/v1/pricing/quotes")
    PriceQuoteView quote(@RequestBody PriceQuoteQuery request);

    @GetExchange("/internal/v1/policies/active")
    PolicyVersionView getActivePolicy(@RequestParam(required = false) Integer version);

    @GetExchange("/internal/v1/services/{id}/requirements")
    ServiceRequirementView getServiceRequirements(@PathVariable UUID id);

    @GetExchange("/internal/v1/service-areas/{wardCode}")
    ServiceAreaView getServiceArea(@PathVariable String wardCode);
}
