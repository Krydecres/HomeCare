package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("stub")
public class CaregiverAccountClientStub implements CaregiverAccountClient {
    @Override
    public UUID getCaregiverId(UUID accountId) {
        return accountId;
    }

    @Override
    public boolean canReceive(UUID accountId) {
        return true;
    }
}
