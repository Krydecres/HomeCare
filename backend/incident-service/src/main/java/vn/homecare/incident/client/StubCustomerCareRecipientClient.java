package vn.homecare.incident.client;

import java.util.UUID;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.homecare.incident.client.dto.CareRecipientOwnershipResponse;

/** Stub của CustomerCareRecipientClient – chỉ bật dưới profile "stub". */
@Component
@Primary
@Profile("stub")
public class StubCustomerCareRecipientClient implements CustomerCareRecipientClient {

    @Override
    public CareRecipientOwnershipResponse checkOwnership(UUID id) {
        throw new UnsupportedOperationException("Stub customer client not wired");
    }
}
