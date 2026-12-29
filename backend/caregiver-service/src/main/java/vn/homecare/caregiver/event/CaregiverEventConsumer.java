package vn.homecare.caregiver.event;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.caregiver.service.AvailabilityService;
import vn.homecare.caregiver.service.CaregiverCancellationService;
import vn.homecare.caregiver.service.CaregiverLevelService;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;

@Component
public class CaregiverEventConsumer {
    private final JsonMapper jsonMapper;
    private final IdempotentConsumer idempotentConsumer;
    private final CaregiverLevelService caregiverLevelService;
    private final AvailabilityService availabilityService;
    private final CaregiverCancellationService cancellationService;

    public CaregiverEventConsumer(
            JsonMapper jsonMapper,
            IdempotentConsumer idempotentConsumer,
            CaregiverLevelService caregiverLevelService,
            AvailabilityService availabilityService,
            CaregiverCancellationService cancellationService) {
        this.jsonMapper = jsonMapper;
        this.idempotentConsumer = idempotentConsumer;
        this.caregiverLevelService = caregiverLevelService;
        this.availabilityService = availabilityService;
        this.cancellationService = cancellationService;
    }

    @RabbitListener(queues = "caregiver.shift.completed")
    public void shiftCompleted(Message message) {
        EventEnvelope<ShiftCompletedEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null
                && event.payload().shiftId() != null
                && event.payload().caregiverId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "caregiver.shift.completed",
                () -> caregiverLevelService.recordCompletedShift(event.payload().caregiverId()));
    }

    @RabbitListener(queues = "caregiver.review.submitted")
    public void reviewSubmitted(Message message) {
        EventEnvelope<ReviewSubmittedEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null
                && event.payload().reviewId() != null
                && event.payload().caregiverId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "caregiver.review.submitted",
                () -> caregiverLevelService.recordReview(
                        event.payload().caregiverId(), event.payload().score()));
    }

    @RabbitListener(queues = "caregiver.incident.closed")
    public void incidentClosed(Message message) {
        EventEnvelope<IncidentClosedEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null
                && event.payload().incidentId() != null
                && event.payload().caregiverId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "caregiver.incident.closed",
                () -> caregiverLevelService.recordClosedIncident(
                        event.payload().caregiverId(), event.payload().caregiverAtFault()));
    }

    @RabbitListener(queues = "caregiver.shift.started")
    public void shiftStarted(Message message) {
        EventEnvelope<ShiftStartedEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null
                && event.payload().shiftId() != null
                && event.payload().caregiverId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "caregiver.shift.started",
                () -> availabilityService.disableUrgentForShiftStart(
                        event.payload().caregiverId()));
    }

    @RabbitListener(queues = "caregiver.shift.cancellation")
    public void shiftCaregiverCancelled(Message message) {
        EventEnvelope<ShiftCaregiverCancelledEvent> event = read(message, new TypeReference<>() {});
        require(event.occurredAt() != null
                && event.payload() != null
                && event.payload().shiftId() != null
                && event.payload().caregiverAccountId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "caregiver.shift.cancellation",
                () -> cancellationService.record(event.payload(), event.occurredAt()));
    }

    private <T> EventEnvelope<T> read(Message message, TypeReference<EventEnvelope<T>> type) {
        try {
            EventEnvelope<T> event = jsonMapper.readValue(message.getBody(), type);
            if (event.eventId() == null) throw new IllegalArgumentException("Event id is required");
            String messageId = message.getMessageProperties().getMessageId();
            if (messageId != null && !event.eventId().toString().equals(messageId)) {
                throw new IllegalArgumentException("Envelope and message event ids differ");
            }
            return event;
        } catch (RuntimeException exception) {
            throw new AmqpRejectAndDontRequeueException("Invalid caregiver event envelope", exception);
        }
    }

    private static void require(boolean valid) {
        if (!valid) throw new AmqpRejectAndDontRequeueException("Caregiver event payload is missing required fields");
    }
}
