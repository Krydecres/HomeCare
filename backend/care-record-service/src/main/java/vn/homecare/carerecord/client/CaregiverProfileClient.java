package vn.homecare.carerecord.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import vn.homecare.carerecord.client.dto.CaregiverIdResponse;

/** Tra cứu caregiverId từ accountId qua caregiver-service (API-SV06-040, R-07). */
public interface CaregiverProfileClient {

    @GetExchange("/internal/v1/caregivers/accounts/{accountId}/id")
    CaregiverIdResponse resolveCaregiverId(@PathVariable UUID accountId);
}
