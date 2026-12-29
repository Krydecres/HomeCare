package vn.homecare.dispatch.event;

import java.util.List;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;
import vn.homecare.dispatch.client.CareContextClient;
import vn.homecare.dispatch.client.CatalogRequirementClient;
import vn.homecare.dispatch.dto.request.CreateDispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.service.MatchingService;
import vn.homecare.dispatch.service.RecurringDispatchService;

@Component
public class DispatchEventConsumer {
    private final JsonMapper jsonMapper;
    private final IdempotentConsumer idempotentConsumer;
    private final DispatchRequestRepository dispatchRepository;
    private final MatchingService matchingService;
    private final CareContextClient careContextClient;
    private final CatalogRequirementClient catalogRequirementClient;
    private final RecurringDispatchService recurringDispatchService;

    public DispatchEventConsumer(
            JsonMapper jsonMapper,
            IdempotentConsumer idempotentConsumer,
            DispatchRequestRepository dispatchRepository,
            MatchingService matchingService,
            CareContextClient careContextClient,
            CatalogRequirementClient catalogRequirementClient,
            RecurringDispatchService recurringDispatchService) {
        this.jsonMapper = jsonMapper;
        this.idempotentConsumer = idempotentConsumer;
        this.dispatchRepository = dispatchRepository;
        this.matchingService = matchingService;
        this.careContextClient = careContextClient;
        this.catalogRequirementClient = catalogRequirementClient;
        this.recurringDispatchService = recurringDispatchService;
    }

    @RabbitListener(queues = "dispatch.booking.confirmed")
    public void bookingConfirmed(Message message) {
        EventEnvelope<BookingConfirmedEvent> event = read(message, new TypeReference<>() {});
        var booking = event.payload();
        require(booking != null
                && booking.bookingId() != null
                && booking.careRecipientId() != null
                && booking.careServiceId() != null
                && booking.shifts() != null);
        idempotentConsumer.runOnce(event.eventId(), "dispatch.booking.confirmed", () -> {
            recurringDispatchService.onBookingConfirmed(booking);
            var context = careContextClient.getCareContext(booking.careRecipientId());
            var requirements = catalogRequirementClient.getRequirements(booking.careServiceId());
            require(context != null
                    && context.latitude() != null
                    && context.longitude() != null
                    && requirements != null);
            int index = 0;
            for (var shift : booking.shifts()) {
                require(shift.shiftId() != null && shift.startAt() != null && shift.endAt() != null);
                CreateDispatchRequest dispatch = new CreateDispatchRequest(
                        shift.shiftId(),
                        booking.bookingId(),
                        booking.careServiceId(),
                        requirements.serviceCode(),
                        shift.startAt(),
                        shift.endAt(),
                        context.latitude(),
                        context.longitude(),
                        "URGENT".equals(booking.bookingType()),
                        null,
                        requirements.requiredSkills(),
                        requirements.medicalLicenseRequired(),
                        false,
                        context.livesAlone(),
                        "HIGH".equals(context.dependencyLevel()),
                        List.of(),
                        booking.wardCode() != null ? booking.wardCode() : context.wardCode());
                if ("RECURRING".equals(booking.bookingType()) && index++ > 0) {
                    matchingService.createPending(dispatch);
                } else {
                    matchingService.createAndMatch(dispatch);
                }
            }
        });
    }

    @RabbitListener(queues = "dispatch.dispatch.assigned")
    public void recurringShiftAssigned(Message message) {
        EventEnvelope<java.util.Map<String, Object>> event = read(message, new TypeReference<>() {});
        require(event.payload() != null
                && event.payload().get("bookingId") != null
                && event.payload().get("shiftId") != null
                && event.payload().get("caregiverId") != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "dispatch.dispatch.assigned",
                () -> recurringDispatchService.onAssigned(
                        java.util.UUID.fromString(
                                event.payload().get("bookingId").toString()),
                        java.util.UUID.fromString(event.payload().get("shiftId").toString()),
                        java.util.UUID.fromString(
                                event.payload().get("caregiverId").toString())));
    }

    @RabbitListener(queues = "dispatch.dispatch.no-match")
    public void recurringFirstNoMatch(Message message) {
        EventEnvelope<java.util.Map<String, Object>> event = read(message, new TypeReference<>() {});
        require(event.payload() != null && event.payload().get("bookingId") != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "dispatch.dispatch.no-match",
                () -> recurringDispatchService.onFirstNoMatch(java.util.UUID.fromString(
                        event.payload().get("bookingId").toString())));
    }

    @RabbitListener(queues = "dispatch.caregiver.suspended")
    public void caregiverSuspended(Message message) {
        EventEnvelope<CaregiverSuspendedEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null && event.payload().caregiverId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "dispatch.caregiver.suspended",
                () ->
                        dispatchRepository
                                .findBySelectedCaregiverIdAndStatus(
                                        event.payload().caregiverId(), DispatchStatus.ASSIGNED)
                                .stream()
                                .filter(request -> request.getStartAt().isAfter(java.time.Instant.now()))
                                .map(r -> r.getShiftId())
                                .forEach(shift -> matchingService.replace(shift, "CAREGIVER_SUSPENDED")));
    }

    @RabbitListener(queues = "dispatch.caregiver.license-expiring")
    public void caregiverLicenseExpiring(Message message) {
        EventEnvelope<java.util.Map<String, Object>> event = read(message, new TypeReference<>() {});
        require(event.payload() != null
                && event.payload().get("caregiverId") != null
                && event.payload().get("expiresAt") != null);
        if (!"PRACTICE_LICENSE".equals(event.payload().get("documentType"))) return;
        if (!"7".equals(event.payload().get("daysRemaining").toString())) return;
        java.time.Instant expiresAt = java.time.LocalDate.parse(
                        event.payload().get("expiresAt").toString())
                .atStartOfDay(java.time.ZoneOffset.UTC)
                .toInstant();
        idempotentConsumer.runOnce(
                event.eventId(),
                "dispatch.caregiver.license-expiring",
                () -> dispatchRepository
                        .findBySelectedCaregiverIdAndStatus(
                                java.util.UUID.fromString(
                                        event.payload().get("caregiverId").toString()),
                                DispatchStatus.ASSIGNED)
                        .stream()
                        .filter(r -> r.getStartAt().isAfter(expiresAt))
                        .forEach(r -> matchingService.replace(r.getShiftId(), "CAREGIVER_LICENSE_EXPIRING")));
    }

    @RabbitListener(queues = "dispatch.caregiver.medical-license-expired")
    public void caregiverMedicalLicenseExpired(Message message) {
        EventEnvelope<CaregiverSuspendedEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null && event.payload().caregiverId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "dispatch.caregiver.medical-license-expired",
                () ->
                        dispatchRepository
                                .findBySelectedCaregiverIdAndStatus(
                                        event.payload().caregiverId(), DispatchStatus.ASSIGNED)
                                .stream()
                                .filter(request -> request.isRequiresMedicalLicense()
                                        && request.getStartAt().isAfter(java.time.Instant.now()))
                                .forEach(request -> matchingService.replace(
                                        request.getShiftId(), "CAREGIVER_MEDICAL_LICENSE_EXPIRED")));
    }

    @RabbitListener(queues = "dispatch.booking.cancelled")
    public void bookingCancelled(Message message) {
        EventEnvelope<BookingCancelledEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null && event.payload().bookingId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "dispatch.booking.cancelled",
                () -> matchingService.cancelBooking(event.payload().bookingId()));
    }

    @RabbitListener(queues = "dispatch.care.no-show-detected")
    public void caregiverNoShow(Message message) {
        EventEnvelope<CareNoShowDetectedEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null && event.payload().shiftId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "dispatch.care.no-show-detected",
                () -> matchingService.replace(event.payload().shiftId(), "CAREGIVER_NO_SHOW"));
    }

    @RabbitListener(queues = "dispatch.shift.caregiver-cancelled")
    public void caregiverCancelledShift(Message message) {
        EventEnvelope<ShiftCaregiverCancelledEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null && event.payload().shiftId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "dispatch.shift.caregiver-cancelled",
                () -> matchingService.replace(
                        event.payload().shiftId(),
                        "CAREGIVER_CANCELLED",
                        event.payload().backupCaregiverId()));
    }

    @RabbitListener(queues = "dispatch.caregiver.availability-changed")
    public void caregiverAvailabilityChanged(Message message) {
        EventEnvelope<CaregiverAvailabilityChangedEvent> event = read(message, new TypeReference<>() {});
        require(event.payload() != null && event.payload().caregiverId() != null);
        idempotentConsumer.runOnce(
                event.eventId(),
                "dispatch.caregiver.availability-changed",
                () -> dispatchRepository.findByStatusOrderByStartAtAsc(DispatchStatus.SEARCHING).stream()
                        .filter(request -> request.getStartAt().isAfter(java.time.Instant.now()))
                        .forEach(request -> matchingService.retry(request.getId())));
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
            throw new AmqpRejectAndDontRequeueException("Invalid dispatch event envelope", exception);
        }
    }

    private static void require(boolean valid) {
        if (!valid) throw new AmqpRejectAndDontRequeueException("Dispatch event payload is missing required fields");
    }
}
