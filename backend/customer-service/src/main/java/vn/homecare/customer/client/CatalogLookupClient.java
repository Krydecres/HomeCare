package vn.homecare.customer.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * Synchronous internal client to catalog-service (SV07) for service area status and hospital directory verification
 * (US-02-003, US-02-012, R-07, R-37).
 */
@HttpExchange("/internal/v1")
public interface CatalogLookupClient {

    @GetExchange("/service-areas/{wardCode}")
    CatalogAreaView getServiceArea(@PathVariable String wardCode);

    @GetExchange("/hospitals/{id}")
    CatalogHospitalView getHospital(@PathVariable UUID id);
}
