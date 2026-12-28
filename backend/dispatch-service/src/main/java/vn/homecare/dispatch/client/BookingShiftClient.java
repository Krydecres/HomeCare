package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/internal/v1/shifts")
public interface BookingShiftClient {
    @GetExchange("/{id}")
    BookingShiftView getShift(@PathVariable UUID id);
}
