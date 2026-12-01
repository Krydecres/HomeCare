package vn.homecare.common.event;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.outbox.OutboxPublisher;

/**
 * Declares the queues a service consumes from exchange {@code homecare.events} following NM-0062: one durable queue
 * {@code <service>.<routing-key>} per event, each dead-lettered to {@code <queue>.dlq} (US-11-007). Use together with
 * {@code spring.rabbitmq.listener.simple.retry.*} (3 attempts, backoff) and {@code default-requeue-rejected=false}, so a
 * message that keeps failing lands in the DLQ instead of looping.
 *
 * <pre>{@code
 * @Bean
 * Declarables reportQueues(TopicExchange homecareEventsExchange) {
 *     return EventSubscriptions.declare("report-service", List.of("audit.recorded"), homecareEventsExchange);
 * }
 * @RabbitListener(queues = "report-service.audit.recorded")
 * }</pre>
 */
public final class EventSubscriptions {

    private static final TypeReference<EventEnvelope<JsonNode>> ENVELOPE = new TypeReference<>() {};

    private EventSubscriptions() {}

    /** Queue name of {@code routingKey} for {@code service} (NM-0062). */
    public static String queueName(String service, String routingKey) {
        return service + "." + routingKey;
    }

    public static Declarables declare(String service, Collection<String> routingKeys, TopicExchange exchange) {
        List<Declarable> declarables = new ArrayList<>();
        for (String key : routingKeys) {
            String name = queueName(service, key);
            Queue dlq = QueueBuilder.durable(name + ".dlq").build();
            Queue queue = QueueBuilder.durable(name)
                    .deadLetterExchange("")
                    .deadLetterRoutingKey(dlq.getName())
                    .build();
            Binding binding = BindingBuilder.bind(queue).to(exchange).with(key);
            declarables.add(dlq);
            declarables.add(queue);
            declarables.add(binding);
        }
        return new Declarables(declarables);
    }

    /** All queue names of {@link #declare}, for {@code @RabbitListener(queues = ...)} SpEL or tests. */
    public static String[] queueNames(String service, Collection<String> routingKeys) {
        return routingKeys.stream().map(key -> queueName(service, key)).toArray(String[]::new);
    }

    /**
     * Reads a message published by {@link OutboxPublisher} (UTF-8 JSON {@link EventEnvelope}); the payload stays a
     * {@link JsonNode} so a consumer only depends on the fields it reads (tolerant reader).
     */
    public static EventEnvelope<JsonNode> read(JsonMapper jsonMapper, Message message) {
        return jsonMapper.readValue(new String(message.getBody(), StandardCharsets.UTF_8), ENVELOPE);
    }
}
