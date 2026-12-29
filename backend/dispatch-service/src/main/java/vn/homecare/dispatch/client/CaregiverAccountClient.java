package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/internal/v1/caregivers/accounts")
public interface CaregiverAccountClient {
    @GetExchange("/{accountId}/id")
    UUID getCaregiverId(@PathVariable UUID accountId);

    @GetExchange("/{accountId}/receiving-eligibility")
    boolean canReceive(@PathVariable UUID accountId);
}
