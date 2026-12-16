package vn.homecare.caregiver.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/** Booking-service authorization contract for customer access to a caregiver public profile. */
@HttpExchange("/internal/v1/bookings")
public interface BookingProfileAccessClient {
    @GetExchange("/{bookingId}/caregiver-profile-access")
    boolean canViewCaregiverProfile(
            @PathVariable UUID bookingId, @RequestParam UUID accountId, @RequestParam UUID caregiverId);
}
