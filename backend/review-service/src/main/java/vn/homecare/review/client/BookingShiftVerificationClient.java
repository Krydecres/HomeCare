package vn.homecare.review.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * R-37 synchronous client to booking-service (TV5) API-SV08-010 to verify shift status/participants when a
 * {@code shift.completed} event has not yet been projected locally.
 */
@HttpExchange("/api/v1/shifts")
public interface BookingShiftVerificationClient {

    @GetExchange("/{id}")
    ShiftVerificationView getShift(@PathVariable UUID id);
}
