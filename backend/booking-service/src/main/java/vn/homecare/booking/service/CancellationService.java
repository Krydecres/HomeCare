package vn.homecare.booking.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.request.CancelBookingRequest;
import vn.homecare.booking.dto.response.CancellationResultResponse;

/** Cancels bookings or individual shifts with policy-based refund & fee splits (US-05-008, OQ-008). */
public interface CancellationService {

    CancellationResultResponse cancelBooking(Jwt jwt, UUID bookingId, CancelBookingRequest request);
}
