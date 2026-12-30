package vn.homecare.payment.event;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;
import vn.homecare.payment.config.PaymentMessagingConfig;
import vn.homecare.payment.service.EarningService;
import vn.homecare.payment.service.PaymentService;
import vn.homecare.payment.service.PenaltyService;
import vn.homecare.payment.service.RefundService;
import vn.homecare.payment.service.RevenueSplitService;

/**
 * Idempotent RabbitMQ consumer for payment-service (09_Service_Catalog SV11, R-09, OQ-044).
 */
@Component
public class PaymentEventListener {

    private static final TypeReference<EventEnvelope<JsonNode>> ENVELOPE_TYPE = new TypeReference<>() {};

    private final IdempotentConsumer idempotentConsumer;
    private final RevenueSplitService revenueSplitService;
    private final RefundService refundService;
    private final EarningService earningService;
    private final PenaltyService penaltyService;
    private final PaymentService paymentService;
    private final JsonMapper jsonMapper;

    public PaymentEventListener(
            IdempotentConsumer idempotentConsumer,
            RevenueSplitService revenueSplitService,
            RefundService refundService,
            EarningService earningService,
            PenaltyService penaltyService,
            PaymentService paymentService,
            JsonMapper jsonMapper) {
        this.idempotentConsumer = idempotentConsumer;
        this.revenueSplitService = revenueSplitService;
        this.refundService = refundService;
        this.earningService = earningService;
        this.penaltyService = penaltyService;
        this.paymentService = paymentService;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_BOOKING_CREATED)
    public void onBookingCreated(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_BOOKING_CREATED, () -> {
            // Event acknowledged idempotently; payment creation pulls authoritative amount on customer initiation.
        });
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_SHIFT_COMPLETED)
    public void onShiftCompleted(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_SHIFT_COMPLETED, () -> {
            UUID shiftId = uuidField(env.payload(), "shiftId");
            if (shiftId != null) {
                revenueSplitService.recordShiftCompletion(shiftId, env.occurredAt());
            }
        });
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_BOOKING_CANCELLED)
    public void onBookingCancelled(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_BOOKING_CANCELLED, () -> {
            JsonNode p = env.payload();
            UUID bookingId = uuidField(p, "bookingId");
            long refundVnd = longField(p, "refundVnd");
            long caregiverCompVnd = longField(p, "caregiverCompensationVnd");
            String reason = textField(p, "reason");
            if (bookingId != null && refundVnd > 0) {
                refundService.processAutoRefundForBooking(
                        bookingId, refundVnd, reason == null ? "Booking cancelled" : reason);
            }
            if (bookingId != null && caregiverCompVnd > 0) {
                penaltyService.recordPenalty(
                        "BOOKING",
                        bookingId,
                        null,
                        caregiverCompVnd,
                        "Cancellation compensation split to assigned caregiver",
                        "APPLIED");
            }
        });
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_BOOKING_NO_MATCH)
    public void onBookingNoMatch(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_BOOKING_NO_MATCH, () -> {
            UUID bookingId = uuidField(env.payload(), "bookingId");
            long shiftPriceVnd = env.payload().path("shiftPriceVnd").asLong(0L);
            if (bookingId != null && shiftPriceVnd > 0) {
                refundService.processAutoRefundForBooking(bookingId, shiftPriceVnd, "No caregiver match for shift");
            }
        });
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_REPLACEMENT_UNFILLED)
    public void onReplacementUnfilled(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_REPLACEMENT_UNFILLED, () -> {
            UUID bookingId = uuidField(env.payload(), "bookingId");
            long shiftPriceVnd = env.payload().path("shiftPriceVnd").asLong(0L);
            if (bookingId != null && shiftPriceVnd > 0) {
                refundService.processAutoRefundForBooking(
                        bookingId, shiftPriceVnd, "No replacement caregiver for shift");
            }
        });
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_CARE_NO_SHOW)
    public void onCareNoShowDetected(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_CARE_NO_SHOW, () -> {
            UUID bookingId = uuidField(env.payload(), "bookingId");
            UUID shiftId = uuidField(env.payload(), "shiftId");
            if (bookingId != null) {
                refundService.processAutoRefundForBooking(bookingId, Long.MAX_VALUE, "Caregiver no-show");
            }
            if (shiftId != null) {
                penaltyService.recordPenalty("CAREGIVER", shiftId, shiftId, 0L, "No-show recorded", "APPLIED");
            }
        });
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_DISPUTE_RAISED)
    public void onDisputeRaised(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_DISPUTE_RAISED, () -> {
            UUID bookingId = uuidField(env.payload(), "bookingId");
            if (bookingId != null) {
                earningService.holdEarningsForDispute(bookingId);
            }
        });
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_CAREGIVER_SUSPENDED)
    public void onCaregiverSuspended(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_CAREGIVER_SUSPENDED, () -> {
            UUID caregiverId = uuidField(env.payload(), "caregiverId");
            JsonNode dispute = env.payload() == null ? null : env.payload().get("paymentDispute");
            if (caregiverId != null && dispute != null && dispute.asBoolean(false)) {
                earningService.holdPendingEarningsForSuspendedCaregiver(caregiverId);
            }
        });
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_DISPUTE_RESOLVED)
    public void onDisputeResolved(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_DISPUTE_RESOLVED, () -> {
            JsonNode p = env.payload();
            UUID bookingId = uuidField(p, "bookingId");
            long refundAmount = longField(p, "refundAmountVnd");
            boolean favorCustomer = refundAmount > 0;
            if (bookingId != null) {
                if (favorCustomer) {
                    refundService.processAutoRefundForBooking(bookingId, refundAmount, "Dispute resolved");
                }
                earningService.releaseDisputedEarnings(bookingId, favorCustomer);
            }
        });
    }

    @RabbitListener(queues = PaymentMessagingConfig.QUEUE_ACCOUNT_DELETION_REQUESTED)
    public void onAccountDeletionRequested(Message message) {
        EventEnvelope<JsonNode> env = read(message);
        idempotentConsumer.runOnce(env.eventId(), PaymentMessagingConfig.QUEUE_ACCOUNT_DELETION_REQUESTED, () -> {
            UUID accountId = uuidField(env.payload(), "accountId");
            if (accountId != null) {
                paymentService.handleAccountDeletionRequested(accountId);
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

    private static long longField(JsonNode node, String field) {
        return node != null && node.hasNonNull(field) ? node.get(field).asLong(0L) : 0L;
    }

    private static String textField(JsonNode node, String field) {
        return node != null && node.hasNonNull(field) ? node.get(field).asString() : null;
    }
}
