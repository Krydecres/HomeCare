package vn.homecare.review.event;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;
import vn.homecare.review.entity.CompletedShift;
import vn.homecare.review.repository.CompletedShiftRepository;
import vn.homecare.review.service.ReputationService;

/** Idempotent consumer for {@code shift.completed} events on {@code homecare.events} (09_Service_Catalog SV13). */
@Component
public class ShiftCompletedEventListener {

    private static final TypeReference<EventEnvelope<JsonNode>> ENVELOPE_TYPE = new TypeReference<>() {};

    private final IdempotentConsumer idempotentConsumer;
    private final CompletedShiftRepository completedShiftRepository;
    private final ReputationService reputationService;
    private final JsonMapper jsonMapper;

    public ShiftCompletedEventListener(
            IdempotentConsumer idempotentConsumer,
            CompletedShiftRepository completedShiftRepository,
            ReputationService reputationService,
            JsonMapper jsonMapper) {
        this.idempotentConsumer = idempotentConsumer;
        this.completedShiftRepository = completedShiftRepository;
        this.reputationService = reputationService;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = "review-service.shift.completed")
    public void onShiftCompleted(Message message) {
        EventEnvelope<JsonNode> env =
                jsonMapper.readValue(new String(message.getBody(), StandardCharsets.UTF_8), ENVELOPE_TYPE);
        idempotentConsumer.runOnce(env.eventId(), "review-service.shift.completed", () -> {
            JsonNode p = env.payload();
            UUID shiftId = uuidField(p, "shiftId");
            UUID caregiverId = uuidField(p, "caregiverId");
            Instant completedAt = instantField(p, "completedAt", env.occurredAt());
            if (shiftId == null || caregiverId == null) {
                return;
            }
            CompletedShift cs = completedShiftRepository.findByShiftId(shiftId).orElseGet(CompletedShift::new);
            cs.setShiftId(shiftId);
            cs.setBookingId(uuidField(p, "bookingId"));
            cs.setCustomerAccountId(uuidField(p, "customerAccountId"));
            cs.setCaregiverId(caregiverId);
            cs.setCaregiverAccountId(uuidField(p, "caregiverAccountId"));
            cs.setCompletedAt(completedAt);
            cs.setWardCode(
                    p != null && p.hasNonNull("wardCode") ? p.get("wardCode").asString() : null);
            completedShiftRepository.save(cs);
            reputationService.recalculate(caregiverId, "SHIFT_COMPLETED");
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

    private static Instant instantField(JsonNode node, String field, Instant fallback) {
        if (node != null && node.hasNonNull(field)) {
            try {
                return Instant.parse(node.get(field).asString());
            } catch (RuntimeException ignored) {
                return fallback;
            }
        }
        return fallback != null ? fallback : Instant.now();
    }
}
