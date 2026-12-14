package vn.homecare.customer.event;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;
import vn.homecare.customer.entity.ShiftAccessGrant;
import vn.homecare.customer.repository.ShiftAccessGrantRepository;
import vn.homecare.customer.service.CustomerService;

/**
 * Idempotent event consumer for account lifecycle ({@code account.registered}, {@code account.deleted}) and shift
 * assignments ({@code dispatch.assigned}, {@code booking.cancelled}) used by US-14-005 (NM-0312).
 */
@Component
public class AccountEventListener {

    private static final Logger log = LoggerFactory.getLogger(AccountEventListener.class);
    private static final TypeReference<EventEnvelope<JsonNode>> ENVELOPE_TYPE = new TypeReference<>() {};

    private final IdempotentConsumer idempotentConsumer;
    private final CustomerService customerService;
    private final ShiftAccessGrantRepository shiftAccessGrantRepository;
    private final JsonMapper jsonMapper;

    public AccountEventListener(
            IdempotentConsumer idempotentConsumer,
            CustomerService customerService,
            ShiftAccessGrantRepository shiftAccessGrantRepository,
            JsonMapper jsonMapper) {
        this.idempotentConsumer = idempotentConsumer;
        this.customerService = customerService;
        this.shiftAccessGrantRepository = shiftAccessGrantRepository;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = "customer-service.account.registered")
    public void onAccountRegistered(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), "customer-service.account.registered", () -> {
            UUID accountId = uuidField(env.payload(), "accountId");
            if (accountId != null) {
                customerService.registerFromEvent(
                        accountId, textField(env.payload(), "displayName"), textField(env.payload(), "phone"));
            }
        });
    }

    @RabbitListener(queues = "customer-service.account.deleted")
    public void onAccountDeleted(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), "customer-service.account.deleted", () -> {
            UUID accountId = uuidField(env.payload(), "accountId");
            if (accountId != null) {
                customerService.markDeletedFromEvent(accountId);
            }
        });
    }

    @RabbitListener(queues = "customer-service.dispatch.assigned")
    public void onDispatchAssigned(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), "customer-service.dispatch.assigned", () -> {
            JsonNode p = env.payload();
            UUID shiftId = uuidField(p, "shiftId");
            UUID recipientId = uuidField(p, "careRecipientId");
            UUID caregiverAccountId = uuidField(p, "caregiverAccountId");
            Instant startTime = instantField(p, "startTime");
            Instant endTime = instantField(p, "endTime");
            if (shiftId == null
                    || recipientId == null
                    || caregiverAccountId == null
                    || startTime == null
                    || endTime == null) {
                log.debug("Ignoring dispatch.assigned {} missing shift access fields", env.eventId());
                return;
            }
            ShiftAccessGrant grant =
                    shiftAccessGrantRepository.findByShiftId(shiftId).orElseGet(ShiftAccessGrant::new);
            grant.setShiftId(shiftId);
            grant.setCareRecipientId(recipientId);
            grant.setCaregiverAccountId(caregiverAccountId);
            grant.setCaregiverName(textField(p, "caregiverName"));
            grant.setCaregiverAvatarKey(textField(p, "caregiverAvatarKey"));
            grant.setStartTime(startTime);
            grant.setEndTime(endTime);
            grant.setRevoked(false);
            shiftAccessGrantRepository.save(grant);
        });
    }

    @RabbitListener(queues = "customer-service.booking.cancelled")
    public void onBookingCancelled(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), "customer-service.booking.cancelled", () -> {
            UUID shiftId = uuidField(env.payload(), "shiftId");
            if (shiftId != null) {
                shiftAccessGrantRepository.findByShiftId(shiftId).ifPresent(grant -> {
                    grant.setRevoked(true);
                    shiftAccessGrantRepository.save(grant);
                });
            }
        });
    }

    private EventEnvelope<JsonNode> read(Message message) {
        return jsonMapper.readValue(new String(message.getBody(), StandardCharsets.UTF_8), ENVELOPE_TYPE);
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

    private static String textField(JsonNode node, String field) {
        return node != null && node.hasNonNull(field) ? node.get(field).asString() : null;
    }

    private static Instant instantField(JsonNode node, String field) {
        String text = textField(node, field);
        return text == null ? null : Instant.parse(text);
    }
}
