package vn.homecare.carerecord.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import vn.homecare.carerecord.client.dto.CareRecipientOwnershipResponse;

/** Kiểm tra quyền sở hữu care-recipient qua customer-service (API-SV05-018, R-07). */
public interface CustomerCareRecipientClient {

    @GetExchange("/internal/v1/care-recipients/{id}/ownership")
    CareRecipientOwnershipResponse checkOwnership(@PathVariable UUID id);
}
