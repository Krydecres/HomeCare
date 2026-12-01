package vn.homecare.notification.client;

import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Local stand-in for customer-service API-SV05-017 (R-37) – only with profile {@code stub}, never by default. Remove the
 * profile once customer-service (TV2) serves the endpoint.
 */
@Component
@Primary
@Profile("stub")
public class StubCareContextClient implements CareContextClient {

    @Override
    public CareContextView careContext(UUID id) {
        return new CareContextView(
                id,
                true,
                List.of(new CareContextView.EmergencyContactView("Người thân (stub)", "0900000000", "CHILD")));
    }
}
