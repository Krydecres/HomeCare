package vn.homecare.booking.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.request.RescheduleBookingRequest;
import vn.homecare.booking.dto.response.BookingResponse;

/** Reschedules an upcoming shift within the >24h free-reschedule window (US-05-009, API-SV08-006). */
public interface RescheduleService {

    BookingResponse reschedule(Jwt jwt, UUID bookingId, RescheduleBookingRequest request);
}
