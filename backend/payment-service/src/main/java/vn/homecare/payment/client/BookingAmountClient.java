package vn.homecare.payment.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

/**
 * Synchronous internal client for booking-service API-SV08-015 & API-SV08-016 (R-36/R-37).
 */
public interface BookingAmountClient {

    @GetExchange("/internal/v1/bookings/{id}")
    BookingAmountView getBooking(@PathVariable("id") UUID id);

    @GetExchange("/internal/v1/shifts/{id}")
    BookingShiftView getShift(@PathVariable("id") UUID id);
}
