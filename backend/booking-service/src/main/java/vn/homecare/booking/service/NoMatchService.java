package vn.homecare.booking.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.request.RelaxedSearchRequest;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.NoMatchOptionsResponse;
import vn.homecare.booking.dto.response.WaitlistEntryResponse;

/** Recovery options when dispatch cannot find a caregiver: alternative slots, relaxed search, and waitlist (WF-C-16). */
public interface NoMatchService {

    NoMatchOptionsResponse getNoMatchOptions(Jwt jwt, UUID bookingId);

    BookingResponse selectAlternativeSlot(Jwt jwt, UUID bookingId, UUID slotId);

    BookingResponse triggerRelaxedSearch(Jwt jwt, UUID bookingId, RelaxedSearchRequest request);

    WaitlistEntryResponse joinBookingWaitlist(Jwt jwt, UUID bookingId);
}
