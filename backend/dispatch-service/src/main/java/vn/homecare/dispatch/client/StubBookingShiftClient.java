package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("stub")
public class StubBookingShiftClient implements BookingShiftClient {
    @Override
    public BookingShiftView getShift(UUID id) {
        throw new IllegalStateException("Booking shift unavailable in stub profile");
    }
}
