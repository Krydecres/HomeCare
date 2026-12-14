package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

/** Query filters for listing bookings (API-SV08-003, US-05-007). */
public record BookingSearchRequest(
        @Pattern(regexp = "UPCOMING|PAST|CANCELLED|ALL") String tab,

        @Pattern(regexp = "PENDING_PAYMENT|SEARCHING|CONFIRMED|IN_PROGRESS|COMPLETED|CANCELLED|NO_MATCH")
        String status,

        UUID careRecipientId,
        @Min(0) Integer page,
        @Min(1) @Max(100) Integer size) {

    public int pageOrDefault() {
        return page == null ? 0 : page;
    }

    public int sizeOrDefault() {
        return size == null ? 20 : size;
    }
}
