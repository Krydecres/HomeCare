package vn.homecare.carerecord.config;

import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.homecare.common.event.EventSubscriptions;

/** RabbitMQ queues for care-record-service (dispatch.assigned). */
@Configuration
public class CareRecordMessagingConfig {

    public static final String QUEUE_DISPATCH_ASSIGNED = "care-record-service.dispatch.assigned";

    @Bean
    public Declarables careRecordQueues(TopicExchange homecareEventsExchange) {
        return EventSubscriptions.declare(
                "care-record-service", java.util.List.of("dispatch.assigned"), homecareEventsExchange);
    }
}
