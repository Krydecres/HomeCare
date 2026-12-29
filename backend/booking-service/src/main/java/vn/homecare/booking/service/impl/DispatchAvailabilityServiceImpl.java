package vn.homecare.booking.service.impl;

import java.time.Instant;
import java.util.UUID;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;
import vn.homecare.booking.client.DispatchAvailabilityClient;
import vn.homecare.booking.service.DispatchAvailabilityService;

@Service
public class DispatchAvailabilityServiceImpl implements DispatchAvailabilityService {
    private final DispatchAvailabilityClient client;
    private final CircuitBreakerFactory<?, ?> circuitBreakers;

    public DispatchAvailabilityServiceImpl(
            DispatchAvailabilityClient client, CircuitBreakerFactory<?, ?> circuitBreakers) {
        this.client = client;
        this.circuitBreakers = circuitBreakers;
    }

    @Override
    public int availableCount(UUID shiftId, Instant startAt, Instant endAt) {
        return circuitBreakers
                .create("dispatch-service")
                .run(() -> Math.max(0, client.countAvailable(shiftId, startAt, endAt)), ignored -> 0);
    }
}
