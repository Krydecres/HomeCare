package vn.homecare.payment.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

/**
 * Synchronous internal client for caregiver-service account lookup API-SV06-055 and partner affiliation contract
 * API-SV06-037 (NM-0278, R-37).
 */
public interface CaregiverAffiliationClient {

    @GetExchange("/internal/v1/caregivers/accounts/{accountId}/id")
    UUID getCaregiverIdByAccountId(@PathVariable("accountId") UUID accountId);

    @GetExchange("/internal/v1/caregivers/{id}/affiliation")
    AffiliationContractResponse getAffiliation(@PathVariable("id") UUID caregiverId);
}
