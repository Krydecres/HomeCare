package vn.homecare.catalog.event;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.catalog.service.CompensationVoucherService;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;

@Component
public class CompensationVoucherEventListener {
    private static final String QUEUE = "catalog-service.booking.replacement-unfilled";
    private static final TypeReference<EventEnvelope<JsonNode>> ENVELOPE_TYPE = new TypeReference<>() {};
    private final IdempotentConsumer idempotentConsumer;
    private final CompensationVoucherService vouchers;
    private final JsonMapper jsonMapper;

    public CompensationVoucherEventListener(
            IdempotentConsumer idempotentConsumer, CompensationVoucherService vouchers, JsonMapper jsonMapper) {
        this.idempotentConsumer = idempotentConsumer;
        this.vouchers = vouchers;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = QUEUE)
    public void onReplacementUnfilled(Message message) {
        EventEnvelope<JsonNode> event =
                jsonMapper.readValue(new String(message.getBody(), StandardCharsets.UTF_8), ENVELOPE_TYPE);
        idempotentConsumer.runOnce(event.eventId(), QUEUE, () -> {
            JsonNode payload = event.payload();
            vouchers.issueForUnfilledReplacement(
                    UUID.fromString(payload.path("shiftId").asString()),
                    UUID.fromString(payload.path("customerAccountId").asString()),
                    payload.path("shiftPriceVnd").asLong());
        });
    }
}
