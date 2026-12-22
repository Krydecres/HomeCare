package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("stub")
public class CareContextClientStub implements CareContextClient {
    @Override
    public CareContextView getCareContext(UUID id) {
        throw new IllegalStateException("Care context unavailable in stub profile");
    }
}
