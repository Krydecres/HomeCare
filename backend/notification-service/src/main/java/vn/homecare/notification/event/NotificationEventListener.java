package vn.homecare.notification.event;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.EventSubscriptions;
import vn.homecare.common.event.IdempotentConsumer;
import vn.homecare.notification.config.NotificationMessagingConfig;
import vn.homecare.notification.service.NotificationService;

/**
 * Every subscribed event → {@link NotificationService#handleEvent}. Idempotent per (eventId, queue) – R-09, US-11-007;
 * a handler error is retried 3 times then dead-lettered.
 */
@Component
public class NotificationEventListener {

    private final NotificationService notificationService;
    private final IdempotentConsumer idempotentConsumer;
    private final JsonMapper jsonMapper;

    public NotificationEventListener(
            NotificationService notificationService, IdempotentConsumer idempotentConsumer, JsonMapper jsonMapper) {
        this.notificationService = notificationService;
        this.idempotentConsumer = idempotentConsumer;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = "#{@notificationQueueNames}")
    public void onEvent(Message message) {
        EventEnvelope<JsonNode> event = EventSubscriptions.read(jsonMapper, message);
        String consumer = EventSubscriptions.queueName(NotificationMessagingConfig.SERVICE, event.eventType());
        idempotentConsumer.runOnce(event.eventId(), consumer, () -> notificationService.handleEvent(event));
    }
}
