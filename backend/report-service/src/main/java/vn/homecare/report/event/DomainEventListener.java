package vn.homecare.report.event;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.EventSubscriptions;
import vn.homecare.common.event.IdempotentConsumer;
import vn.homecare.report.config.ReportMessagingConfig;
import vn.homecare.report.service.ReportProjectionService;

/**
 * Business events → report read models (US-13-001, 13-002, 13-005). One consumer name per routing key so a replay of
 * one queue never blocks another (R-09).
 */
@Component
public class DomainEventListener {

    private final ReportProjectionService projectionService;
    private final IdempotentConsumer idempotentConsumer;
    private final JsonMapper jsonMapper;

    public DomainEventListener(
            ReportProjectionService projectionService, IdempotentConsumer idempotentConsumer, JsonMapper jsonMapper) {
        this.projectionService = projectionService;
        this.idempotentConsumer = idempotentConsumer;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = "#{@reportProjectionQueueNames}")
    public void onEvent(Message message) {
        EventEnvelope<JsonNode> event = EventSubscriptions.read(jsonMapper, message);
        String consumer = EventSubscriptions.queueName(ReportMessagingConfig.SERVICE, event.eventType());
        idempotentConsumer.runOnce(event.eventId(), consumer, () -> projectionService.apply(event));
    }
}
