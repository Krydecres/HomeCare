package vn.homecare.carerecord.event;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.carerecord.config.CareRecordMessagingConfig;
import vn.homecare.carerecord.service.VisitService;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;

/** Idempotent RabbitMQ listener for care-record-service. */
@Component
public class CareRecordEventListener {

    private static final TypeReference<EventEnvelope<JsonNode>> ENVELOPE_TYPE = new TypeReference<>() {};

    private final IdempotentConsumer idempotentConsumer;
    private final VisitService visitService;
    private final JsonMapper jsonMapper;

    public CareRecordEventListener(
            IdempotentConsumer idempotentConsumer, VisitService visitService, JsonMapper jsonMapper) {
        this.idempotentConsumer = idempotentConsumer;
        this.visitService = visitService;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = CareRecordMessagingConfig.QUEUE_DISPATCH_ASSIGNED)
    public void onDispatchAssigned(Message message) {
        EventEnvelope<JsonNode> env =
                jsonMapper.readValue(new String(message.getBody(), StandardCharsets.UTF_8), ENVELOPE_TYPE);
        idempotentConsumer.runOnce(env.eventId(), CareRecordMessagingConfig.QUEUE_DISPATCH_ASSIGNED, () -> {
            JsonNode p = env.payload();
            UUID shiftId = uuidField(p, "shiftId");
            UUID careRecipientId = uuidField(p, "careRecipientId");
            UUID caregiverId = uuidField(p, "caregiverId");
            if (shiftId != null && caregiverId != null) {
                visitService.handleDispatchAssigned(shiftId, caregiverId, careRecipientId);
            }
        });
    }

    private static UUID uuidField(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        try {
            return UUID.fromString(node.get(field).asString());
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
