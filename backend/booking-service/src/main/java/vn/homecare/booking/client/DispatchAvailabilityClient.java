package vn.homecare.booking.client;

import java.time.Instant;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;

/** API-SV09-013: dispatch owns candidate matching for alternative booking slots. */
public interface DispatchAvailabilityClient {
    @GetExchange("/internal/v1/dispatch-requests/{shiftId}/availability-count")
    int countAvailable(@PathVariable UUID shiftId, @RequestParam Instant startAt, @RequestParam Instant endAt);
}
