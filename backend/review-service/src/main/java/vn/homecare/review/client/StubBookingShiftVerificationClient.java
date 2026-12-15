package vn.homecare.review.client;

import java.time.Instant;
import java.util.UUID;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local stand-in for {@link BookingShiftVerificationClient} enabled ONLY under {@code @Profile("stub")} (R-37). */
@Component
@Primary
@Profile("stub")
public class StubBookingShiftVerificationClient implements BookingShiftVerificationClient {

    @Override
    public ShiftVerificationView getShift(UUID id) {
        Instant completed = Instant.now().minusSeconds(3600);
        return new ShiftVerificationView(
                id,
                UUID.nameUUIDFromBytes(("booking:" + id).getBytes()),
                "COMPLETED",
                null,
                UUID.nameUUIDFromBytes(("cg:" + id).getBytes()),
                null,
                completed,
                completed);
    }
}
