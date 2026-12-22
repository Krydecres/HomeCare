package vn.homecare.caregiver.client;

import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local R-37 stub. Public caregiver profiles stay hidden unless booking-service authorizes access. */
@Component
@Profile("stub")
public class BookingProfileAccessClientStub implements BookingProfileAccessClient {
    @Override
    public boolean canViewCaregiverProfile(UUID bookingId, UUID accountId, UUID caregiverId) {
        return false;
    }
}
