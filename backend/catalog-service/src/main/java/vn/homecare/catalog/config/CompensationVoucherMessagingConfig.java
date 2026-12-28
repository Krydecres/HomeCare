package vn.homecare.catalog.config;

import java.util.List;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.homecare.common.event.EventSubscriptions;

@Configuration
public class CompensationVoucherMessagingConfig {
    @Bean
    public Declarables compensationVoucherQueues(TopicExchange homecareEventsExchange) {
        return EventSubscriptions.declare(
                "catalog-service", List.of("booking.replacement-unfilled"), homecareEventsExchange);
    }
}
