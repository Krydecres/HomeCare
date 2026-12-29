package vn.homecare.caregiver.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.caregiver.service.AvailabilityService;
import vn.homecare.caregiver.service.CaregiverCancellationService;
import vn.homecare.caregiver.service.CaregiverLevelService;
import vn.homecare.common.event.IdempotentConsumer;

class CaregiverEventConsumerTest {
    @Test
    void duplicateCancellationEventRecordsPenaltyOnlyOnce() {
        JsonMapper mapper = JsonMapper.builder().findAndAddModules().build();
        Set<UUID> seen = new HashSet<>();
        IdempotentConsumer idempotent = mock(IdempotentConsumer.class);
        org.mockito.Mockito.doAnswer(inv -> {
                    UUID id = inv.getArgument(0);
                    Runnable action = inv.getArgument(2);
                    if (seen.add(id)) action.run();
                    return null;
                })
                .when(idempotent)
                .runOnce(any(), eq("caregiver.shift.cancellation"), any());
        CaregiverCancellationService cancellations = mock(CaregiverCancellationService.class);
        CaregiverEventConsumer consumer = new CaregiverEventConsumer(
                mapper, idempotent, mock(CaregiverLevelService.class), mock(AvailabilityService.class), cancellations);
        UUID eventId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Instant at = Instant.now();
        String json = """
                {"eventId":"%s","eventType":"shift.caregiver-cancelled","version":1,"occurredAt":"%s", "payload":{"shiftId":"%s","caregiverAccountId":"%s","emergency":false,"lateCancellation":true}}
                """.formatted(eventId, at, shiftId, accountId);
        MessageProperties props = new MessageProperties();
        props.setMessageId(eventId.toString());
        Message message = new Message(json.getBytes(StandardCharsets.UTF_8), props);
        consumer.shiftCaregiverCancelled(message);
        consumer.shiftCaregiverCancelled(message);
        verify(cancellations, times(1)).record(any(), eq(at));
    }

    @Test
    void shiftStartedDisablesUrgentAvailabilityOnceForDuplicateEvent() {
        JsonMapper mapper = JsonMapper.builder().findAndAddModules().build();
        Set<UUID> seen = new HashSet<>();
        IdempotentConsumer idempotent = mock(IdempotentConsumer.class);
        org.mockito.Mockito.doAnswer(inv -> {
                    UUID id = inv.getArgument(0);
                    Runnable action = inv.getArgument(2);
                    if (seen.add(id)) {
                        action.run();
                    }
                    return null;
                })
                .when(idempotent)
                .runOnce(any(), eq("caregiver.shift.started"), any());

        CaregiverLevelService levelService = mock(CaregiverLevelService.class);
        AvailabilityService availabilityService = mock(AvailabilityService.class);
        CaregiverEventConsumer consumer = new CaregiverEventConsumer(
                mapper, idempotent, levelService, availabilityService, mock(CaregiverCancellationService.class));

        UUID eventId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        String json = """
                {"eventId":"%s","eventType":"shift.started","version":1,"occurredAt":"%s","payload":{"shiftId":"%s","caregiverId":"%s"}}
                """.formatted(eventId, Instant.now(), shiftId, caregiverId);
        MessageProperties props = new MessageProperties();
        props.setMessageId(eventId.toString());
        Message message = new Message(json.getBytes(StandardCharsets.UTF_8), props);

        consumer.shiftStarted(message);
        consumer.shiftStarted(message);

        verify(availabilityService, times(1)).disableUrgentForShiftStart(caregiverId);
    }
}
