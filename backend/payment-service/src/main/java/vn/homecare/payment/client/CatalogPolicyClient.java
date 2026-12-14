package vn.homecare.payment.client;

import org.springframework.web.service.annotation.GetExchange;

/**
 * Synchronous internal client for catalog-service active pricing/commission policy API-SV07-018 (NM-0278).
 */
public interface CatalogPolicyClient {

    @GetExchange("/internal/v1/policies/active")
    PolicyVersionView getActivePolicy();
}
