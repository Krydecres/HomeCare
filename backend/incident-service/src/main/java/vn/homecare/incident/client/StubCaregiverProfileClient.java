package vn.homecare.incident.client;

import java.util.UUID;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.homecare.incident.client.dto.CaregiverIdResponse;

/** Stub của CaregiverProfileClient – chỉ bật dưới profile "stub". */
@Component
@Primary
@Profile("stub")
public class StubCaregiverProfileClient implements CaregiverProfileClient {

    @Override
    public CaregiverIdResponse resolveCaregiverId(UUID accountId) {
        throw new UnsupportedOperationException("Stub caregiver client not wired");
    }
}
