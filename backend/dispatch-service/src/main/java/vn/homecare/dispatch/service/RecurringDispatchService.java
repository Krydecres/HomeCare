package vn.homecare.dispatch.service;

import java.util.UUID;
import vn.homecare.dispatch.event.BookingConfirmedEvent;

public interface RecurringDispatchService {
    void onBookingConfirmed(BookingConfirmedEvent booking);

    void onAssigned(UUID bookingId, UUID shiftId, UUID caregiverId);

    void onFirstNoMatch(UUID bookingId);

    void leaveChain(UUID bookingId, UUID caregiverId);
}
