package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/internal/v1/bookings")
public interface BookingOwnershipClient {
    @GetExchange("/{bookingId}/caregiver-selection-access")
    boolean canSelectCaregiver(@PathVariable UUID bookingId, @RequestParam UUID accountId);
}
