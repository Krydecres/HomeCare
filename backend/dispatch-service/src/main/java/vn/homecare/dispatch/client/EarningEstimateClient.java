package vn.homecare.dispatch.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/internal/v1/earnings")
public interface EarningEstimateClient {
    @GetExchange("/estimate")
    EarningEstimateView estimate(@RequestParam long grossVnd, @RequestParam UUID caregiverId);
}
