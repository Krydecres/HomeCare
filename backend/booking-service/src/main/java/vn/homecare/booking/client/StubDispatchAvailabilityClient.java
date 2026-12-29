package vn.homecare.booking.client;

import java.time.Instant;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("stub")
public class StubDispatchAvailabilityClient implements DispatchAvailabilityClient {
    @Override
    public int countAvailable(UUID shiftId, Instant startAt, Instant endAt) {
        return 0;
    }
}
