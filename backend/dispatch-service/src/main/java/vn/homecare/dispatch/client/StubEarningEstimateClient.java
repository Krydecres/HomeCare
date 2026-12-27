package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("stub")
public class StubEarningEstimateClient implements EarningEstimateClient {
    @Override
    public EarningEstimateView estimate(long grossVnd, UUID caregiverId) {
        throw new IllegalStateException("Earning estimate unavailable in stub profile");
    }
}
