package vn.homecare.dispatch.client;

import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("stub")
public class PartnerApproverClientStub implements PartnerApproverClient {
    @Override
    public List<UUID> approverAccountIds(UUID partnerOrgId) {
        return List.of();
    }
}
