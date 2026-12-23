package vn.homecare.carerecord.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import vn.homecare.carerecord.client.dto.CareContextResponse;

/** Kiểm tra quyền sở hữu care-recipient qua customer-service (API-SV05-017, R-07).
 * Gọi GET /internal/v1/care-recipients/{id}/care-context, yêu cầu ROLE_SYSTEM. */
public interface CustomerCareRecipientClient {

    @GetExchange("/internal/v1/care-recipients/{id}/care-context")
    CareContextResponse checkOwnership(@PathVariable UUID id);
}
