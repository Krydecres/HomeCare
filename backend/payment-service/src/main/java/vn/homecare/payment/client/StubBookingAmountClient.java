package vn.homecare.payment.client;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** R-37 local stub for booking-service internal amounts until all services run together. */
@Component
@Profile("stub")
public class StubBookingAmountClient implements BookingAmountClient {

    @Override
    public BookingAmountView getBooking(UUID id) {
        return new BookingAmountView(
                id,
                "BK-STUB01",
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "ONE_TIME",
                "PENDING_PAYMENT",
                2,
                500_000L,
                "21550",
                Instant.now().plusSeconds(900),
                List.of());
    }

    @Override
    public BookingShiftView getShift(UUID id) {
        return new BookingShiftView(
                id,
                UUID.randomUUID(),
                "BK-STUB01",
                "SH-STUB01",
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                Instant.now().minusSeconds(14400),
                Instant.now(),
                "COMPLETED",
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                null,
                500_000L,
                2,
                "21550",
                "Phường Quy Nhơn Nam");
    }
}
