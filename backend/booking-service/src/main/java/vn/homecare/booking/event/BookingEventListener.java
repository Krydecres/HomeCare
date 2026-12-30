package vn.homecare.booking.event;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.booking.config.BookingMessagingConfig;
import vn.homecare.booking.service.BookingService;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;

/**
 * Idempotent RabbitMQ event listener for booking-service (09_Service_Catalog SV08, R-09, OQ-044).
 */
@Component
public class BookingEventListener {

    private static final TypeReference<EventEnvelope<JsonNode>> ENVELOPE_TYPE = new TypeReference<>() {};

    private final IdempotentConsumer idempotentConsumer;
    private final BookingService bookingService;
    private final JsonMapper jsonMapper;

    public BookingEventListener(
            IdempotentConsumer idempotentConsumer, BookingService bookingService, JsonMapper jsonMapper) {
        this.idempotentConsumer = idempotentConsumer;
        this.bookingService = bookingService;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = BookingMessagingConfig.QUEUE_PAYMENT_SUCCEEDED)
    public void onPaymentSucceeded(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), BookingMessagingConfig.QUEUE_PAYMENT_SUCCEEDED, () -> {
            UUID bookingId = uuidField(env.payload(), "bookingId");
            if (bookingId != null) {
                bookingService.handlePaymentSucceeded(bookingId);
            }
        });
    }

    @RabbitListener(queues = BookingMessagingConfig.QUEUE_PAYMENT_FAILED)
    public void onPaymentFailed(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), BookingMessagingConfig.QUEUE_PAYMENT_FAILED, () -> {
            UUID bookingId = uuidField(env.payload(), "bookingId");
            if (bookingId != null) {
                bookingService.handlePaymentFailed(bookingId, textField(env.payload(), "reason"));
            }
        });
    }

    @RabbitListener(queues = BookingMessagingConfig.QUEUE_DISPATCH_ASSIGNED)
    public void onDispatchAssigned(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), BookingMessagingConfig.QUEUE_DISPATCH_ASSIGNED, () -> {
            JsonNode p = env.payload();
            UUID shiftId = uuidField(p, "shiftId");
            UUID caregiverId = uuidField(p, "caregiverId");
            UUID caregiverAccountId = uuidField(p, "caregiverAccountId");
            if (caregiverId == null) {
                caregiverId = caregiverAccountId;
            }
            if (caregiverAccountId == null) {
                caregiverAccountId = caregiverId;
            }
            UUID backupCaregiverId = uuidField(p, "backupCaregiverId");
            UUID backupCaregiverAccountId = uuidField(p, "backupCaregiverAccountId");
            if (backupCaregiverId == null) {
                backupCaregiverId = backupCaregiverAccountId;
            }
            if (backupCaregiverAccountId == null) {
                backupCaregiverAccountId = backupCaregiverId;
            }
            if (shiftId != null && caregiverId != null) {
                bookingService.handleDispatchAssigned(
                        shiftId,
                        caregiverId,
                        caregiverAccountId,
                        backupCaregiverId,
                        backupCaregiverAccountId,
                        Math.max(0L, p.path("incentiveVnd").asLong(0L)));
            }
        });
    }

    @RabbitListener(queues = BookingMessagingConfig.QUEUE_RECURRING_BACKUP_PROPOSED)
    public void onRecurringBackupProposed(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), BookingMessagingConfig.QUEUE_RECURRING_BACKUP_PROPOSED, () -> {
            UUID bookingId = uuidField(env.payload(), "bookingId");
            UUID backupId = uuidField(env.payload(), "backupCaregiverId");
            UUID backupAccountId = uuidField(env.payload(), "backupCaregiverAccountId");
            if (bookingId != null && backupId != null && backupAccountId != null) {
                bookingService.handleRecurringBackupProposed(bookingId, backupId, backupAccountId);
            }
        });
    }

    @RabbitListener(queues = BookingMessagingConfig.QUEUE_DISPATCH_NO_MATCH)
    public void onDispatchNoMatch(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), BookingMessagingConfig.QUEUE_DISPATCH_NO_MATCH, () -> {
            UUID shiftId = uuidField(env.payload(), "shiftId");
            UUID bookingId = uuidField(env.payload(), "bookingId");
            if (shiftId != null || bookingId != null) {
                if (env.payload().path("replacementRequested").asBoolean(false)) {
                    bookingService.handleDispatchReplacementNoMatch(
                            bookingId, shiftId, uuidField(env.payload(), "previousCaregiverId"));
                } else {
                    bookingService.handleDispatchNoMatch(bookingId, shiftId);
                }
            }
        });
    }

    @RabbitListener(queues = BookingMessagingConfig.QUEUE_DISPATCH_REPLACEMENT_NEEDED)
    public void onDispatchReplacementNeeded(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), BookingMessagingConfig.QUEUE_DISPATCH_REPLACEMENT_NEEDED, () -> {
            UUID shiftId = uuidField(env.payload(), "shiftId");
            if (shiftId != null) {
                bookingService.handleDispatchReplacementNeeded(
                        shiftId,
                        uuidField(env.payload(), "previousCaregiverId"),
                        textField(env.payload(), "reasonCode"));
            }
        });
    }

    @RabbitListener(queues = BookingMessagingConfig.QUEUE_CARE_CHECKED_IN)
    public void onCareCheckedIn(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), BookingMessagingConfig.QUEUE_CARE_CHECKED_IN, () -> {
            UUID shiftId = uuidField(env.payload(), "shiftId");
            if (shiftId != null) {
                bookingService.handleCareCheckedIn(shiftId);
            }
        });
    }

    @RabbitListener(queues = BookingMessagingConfig.QUEUE_CARE_CHECKED_OUT)
    public void onCareCheckedOut(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), BookingMessagingConfig.QUEUE_CARE_CHECKED_OUT, () -> {
            UUID shiftId = uuidField(env.payload(), "shiftId");
            if (shiftId != null) {
                bookingService.handleCareCheckedOut(shiftId);
            }
        });
    }

    @RabbitListener(queues = BookingMessagingConfig.QUEUE_ACCOUNT_DELETION_REQUESTED)
    public void onAccountDeletionRequested(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), BookingMessagingConfig.QUEUE_ACCOUNT_DELETION_REQUESTED, () -> {
            UUID accountId = uuidField(env.payload(), "accountId");
            if (accountId != null) {
                bookingService.handleAccountDeletionRequested(accountId);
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
}
