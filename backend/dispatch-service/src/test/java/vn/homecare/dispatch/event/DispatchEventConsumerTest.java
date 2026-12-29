package vn.homecare.dispatch.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;
import vn.homecare.dispatch.client.CareContextClient;
import vn.homecare.dispatch.client.CareContextView;
import vn.homecare.dispatch.client.CatalogRequirementClient;
import vn.homecare.dispatch.dto.request.CreateDispatchRequest;
import vn.homecare.dispatch.dto.response.ServiceRequirementResponse;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.service.MatchingService;

class DispatchEventConsumerTest {
    @Test
    void expiredMedicalLicenseReplacesFutureMedicalShiftsOnly() throws Exception {
        UUID caregiverId = UUID.randomUUID();
        UUID medicalId = UUID.randomUUID();
        UUID ordinaryId = UUID.randomUUID();
        var repo = mock(DispatchRequestRepository.class);
        var matching = mock(MatchingService.class);
        var dedupe = mock(IdempotentConsumer.class);
        doAnswer(invocation -> {
                    ((Runnable) invocation.getArgument(2)).run();
                    return true;
                })
                .when(dedupe)
                .runOnce(any(), eq("dispatch.caregiver.medical-license-expired"), any());
        var medical = new vn.homecare.dispatch.entity.DispatchRequest();
        medical.setShiftId(medicalId);
        medical.setRequiresMedicalLicense(true);
        medical.setStartAt(Instant.parse("2030-01-01T00:00:00Z"));
        var ordinary = new vn.homecare.dispatch.entity.DispatchRequest();
        ordinary.setShiftId(ordinaryId);
        ordinary.setRequiresMedicalLicense(false);
        ordinary.setStartAt(Instant.parse("2030-01-01T00:00:00Z"));
        when(repo.findBySelectedCaregiverIdAndStatus(caregiverId, vn.homecare.dispatch.entity.DispatchStatus.ASSIGNED))
                .thenReturn(List.of(medical, ordinary));
        var consumer = new DispatchEventConsumer(
                JsonMapper.builder().build(),
                dedupe,
                repo,
                matching,
                mock(CareContextClient.class),
                mock(CatalogRequirementClient.class),
                mock(vn.homecare.dispatch.service.RecurringDispatchService.class));
        var event = new EventEnvelope<>(
                UUID.randomUUID(),
                "caregiver.medical-license-expired",
                Instant.now(),
                "caregiver-service",
                "test",
                1,
                java.util.Map.of("caregiverId", caregiverId, "documentType", "PRACTICE_LICENSE"));
        consumer.caregiverMedicalLicenseExpired(
                new Message(JsonMapper.builder().build().writeValueAsBytes(event), new MessageProperties()));
        verify(matching).replace(medicalId, "CAREGIVER_MEDICAL_LICENSE_EXPIRED");
        org.mockito.Mockito.verify(matching, org.mockito.Mockito.never()).replace(eq(ordinaryId), any());
    }

    @Test
    void suspensionReplacesFutureAssignedShiftsOnly() throws Exception {
        UUID caregiverId = UUID.randomUUID();
        UUID pastId = UUID.randomUUID();
        UUID futureId = UUID.randomUUID();
        var repo = mock(DispatchRequestRepository.class);
        var matching = mock(MatchingService.class);
        var dedupe = mock(IdempotentConsumer.class);
        doAnswer(invocation -> {
                    ((Runnable) invocation.getArgument(2)).run();
                    return true;
                })
                .when(dedupe)
                .runOnce(any(), eq("dispatch.caregiver.suspended"), any());
        var past = new vn.homecare.dispatch.entity.DispatchRequest();
        past.setShiftId(pastId);
        past.setStartAt(Instant.parse("2020-01-01T00:00:00Z"));
        var future = new vn.homecare.dispatch.entity.DispatchRequest();
        future.setShiftId(futureId);
        future.setStartAt(Instant.parse("2030-01-01T00:00:00Z"));
        when(repo.findBySelectedCaregiverIdAndStatus(caregiverId, vn.homecare.dispatch.entity.DispatchStatus.ASSIGNED))
                .thenReturn(List.of(past, future));
        var consumer = new DispatchEventConsumer(
                JsonMapper.builder().build(),
                dedupe,
                repo,
                matching,
                mock(CareContextClient.class),
                mock(CatalogRequirementClient.class),
                mock(vn.homecare.dispatch.service.RecurringDispatchService.class));
        var event = new EventEnvelope<>(
                UUID.randomUUID(),
                "caregiver.suspended",
                Instant.now(),
                "caregiver-service",
                "test",
                1,
                java.util.Map.of("caregiverId", caregiverId, "reasonCode", "VERIFICATION_DOCUMENT_EXPIRED"));
        consumer.caregiverSuspended(
                new Message(JsonMapper.builder().build().writeValueAsBytes(event), new MessageProperties()));
        verify(matching).replace(futureId, "CAREGIVER_SUSPENDED");
        org.mockito.Mockito.verify(matching, org.mockito.Mockito.never()).replace(eq(pastId), any());
    }

    @Test
    void licenseExpiringReplacesOnlyShiftsAfterExpiry() throws Exception {
        UUID caregiverId = UUID.randomUUID();
        UUID beforeId = UUID.randomUUID();
        UUID afterId = UUID.randomUUID();
        var repo = mock(DispatchRequestRepository.class);
        var matching = mock(MatchingService.class);
        var dedupe = mock(IdempotentConsumer.class);
        doAnswer(invocation -> {
                    ((Runnable) invocation.getArgument(2)).run();
                    return true;
                })
                .when(dedupe)
                .runOnce(any(), eq("dispatch.caregiver.license-expiring"), any());
        var before = new vn.homecare.dispatch.entity.DispatchRequest();
        before.setShiftId(beforeId);
        before.setStartAt(Instant.parse("2027-01-01T00:00:00Z"));
        var after = new vn.homecare.dispatch.entity.DispatchRequest();
        after.setShiftId(afterId);
        after.setStartAt(Instant.parse("2027-01-03T00:00:00Z"));
        when(repo.findBySelectedCaregiverIdAndStatus(caregiverId, vn.homecare.dispatch.entity.DispatchStatus.ASSIGNED))
                .thenReturn(List.of(before, after));
        var consumer = new DispatchEventConsumer(
                JsonMapper.builder().build(),
                dedupe,
                repo,
                matching,
                mock(CareContextClient.class),
                mock(CatalogRequirementClient.class),
                mock(vn.homecare.dispatch.service.RecurringDispatchService.class));
        var event = new EventEnvelope<>(
                UUID.randomUUID(),
                "caregiver.license-expiring",
                Instant.now(),
                "caregiver-service",
                "test",
                1,
                java.util.Map.of(
                        "caregiverId",
                        caregiverId,
                        "documentType",
                        "PRACTICE_LICENSE",
                        "expiresAt",
                        "2027-01-02",
                        "daysRemaining",
                        7));
        consumer.caregiverLicenseExpiring(
                new Message(JsonMapper.builder().build().writeValueAsBytes(event), new MessageProperties()));
        verify(matching).replace(afterId, "CAREGIVER_LICENSE_EXPIRING");
        org.mockito.Mockito.verify(matching, org.mockito.Mockito.never()).replace(eq(beforeId), any());
    }

    @Test
    void cancelledShiftStartsReplacementOnceForDuplicateEvent() throws Exception {
        UUID shiftId = UUID.randomUUID();
        var matching = mock(MatchingService.class);
        var dedupe = mock(IdempotentConsumer.class);
        var seen = new java.util.concurrent.atomic.AtomicBoolean();
        doAnswer(invocation -> {
                    if (seen.compareAndSet(false, true)) {
                        ((Runnable) invocation.getArgument(2)).run();
                        return true;
                    }
                    return false;
                })
                .when(dedupe)
                .runOnce(any(), eq("dispatch.shift.caregiver-cancelled"), any());
        var consumer = new DispatchEventConsumer(
                JsonMapper.builder().build(),
                dedupe,
                mock(DispatchRequestRepository.class),
                matching,
                mock(CareContextClient.class),
                mock(CatalogRequirementClient.class),
                mock(vn.homecare.dispatch.service.RecurringDispatchService.class));
        var payload = new ShiftCaregiverCancelledEvent(
                UUID.randomUUID(),
                shiftId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "21550",
                Instant.now(),
                false,
                false,
                "Nghỉ",
                UUID.randomUUID());
        var event = new EventEnvelope<>(
                UUID.randomUUID(), "shift.caregiver-cancelled", Instant.now(), "booking-service", "test", 1, payload);
        Message message = new Message(JsonMapper.builder().build().writeValueAsBytes(event), new MessageProperties());

        consumer.caregiverCancelledShift(message);
        consumer.caregiverCancelledShift(message);

        verify(matching).replace(shiftId, "CAREGIVER_CANCELLED", payload.backupCaregiverId());
        verify(dedupe, org.mockito.Mockito.times(2))
                .runOnce(eq(event.eventId()), eq("dispatch.shift.caregiver-cancelled"), any());
    }

    @Test
    void confirmedBookingCreatesDispatchForEachShift() throws Exception {
        UUID bookingId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        var client = mock(CareContextClient.class);
        var catalog = mock(CatalogRequirementClient.class);
        var matching = mock(MatchingService.class);
        var dedupe = mock(IdempotentConsumer.class);
        when(client.getCareContext(recipientId))
                .thenReturn(
                        new CareContextView(13.75, 109.21, true, "HIGH", null, null, null, false, false, false, null));
        when(catalog.getRequirements(serviceId))
                .thenReturn(new ServiceRequirementResponse(
                        serviceId, "HOME_CARE", false, "C1", List.of("BASIC"), 12, true));
        doAnswer(invocation -> {
                    ((Runnable) invocation.getArgument(2)).run();
                    return true;
                })
                .when(dedupe)
                .runOnce(any(), eq("dispatch.booking.confirmed"), any());
        var consumer = new DispatchEventConsumer(
                JsonMapper.builder().build(),
                dedupe,
                mock(DispatchRequestRepository.class),
                matching,
                client,
                catalog,
                mock(vn.homecare.dispatch.service.RecurringDispatchService.class));
        var payload = new BookingConfirmedEvent(
                bookingId,
                "B-001",
                UUID.randomUUID(),
                recipientId,
                serviceId,
                "URGENT",
                "21550",
                Instant.parse("2026-12-23T10:00:00Z"),
                1,
                null,
                false,
                List.of(new BookingConfirmedEvent.ConfirmedShiftPayload(
                        shiftId,
                        "S-001",
                        Instant.parse("2026-12-23T10:00:00Z"),
                        Instant.parse("2026-12-23T12:00:00Z"),
                        100_000L)));
        var event = new EventEnvelope<>(
                UUID.randomUUID(), "booking.confirmed", Instant.now(), "booking-service", "test", 1, payload);
        byte[] bytes = JsonMapper.builder().build().writeValueAsBytes(event);
        consumer.bookingConfirmed(new Message(bytes, new MessageProperties()));
        ArgumentCaptor<CreateDispatchRequest> captured = ArgumentCaptor.forClass(CreateDispatchRequest.class);
        verify(matching).createAndMatch(captured.capture());
        org.junit.jupiter.api.Assertions.assertEquals(
                shiftId, captured.getValue().shiftId());
        org.junit.jupiter.api.Assertions.assertTrue(captured.getValue().urgent());
    }

    @Test
    void recurringBookingWaitsForPrimaryBeforeOfferingLaterShifts() throws Exception {
        UUID bookingId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        var client = mock(CareContextClient.class);
        var catalog = mock(CatalogRequirementClient.class);
        var matching = mock(MatchingService.class);
        var recurring = mock(vn.homecare.dispatch.service.RecurringDispatchService.class);
        var dedupe = mock(IdempotentConsumer.class);
        when(client.getCareContext(recipientId))
                .thenReturn(
                        new CareContextView(13.75, 109.21, true, "HIGH", null, null, null, false, false, false, null));
        when(catalog.getRequirements(serviceId))
                .thenReturn(new ServiceRequirementResponse(serviceId, "HOME_CARE", false, "C1", List.of(), 12, true));
        doAnswer(invocation -> {
                    ((Runnable) invocation.getArgument(2)).run();
                    return true;
                })
                .when(dedupe)
                .runOnce(any(), eq("dispatch.booking.confirmed"), any());
        var consumer = new DispatchEventConsumer(
                JsonMapper.builder().build(),
                dedupe,
                mock(DispatchRequestRepository.class),
                matching,
                client,
                catalog,
                recurring);
        Instant start = Instant.parse("2030-01-10T10:00:00Z");
        var payload = new BookingConfirmedEvent(
                bookingId,
                "B-002",
                UUID.randomUUID(),
                recipientId,
                serviceId,
                "RECURRING",
                "21550",
                start,
                2,
                null,
                true,
                List.of(
                        new BookingConfirmedEvent.ConfirmedShiftPayload(
                                UUID.randomUUID(), "S-001", start, start.plusSeconds(7200), 100_000L),
                        new BookingConfirmedEvent.ConfirmedShiftPayload(
                                UUID.randomUUID(),
                                "S-002",
                                start.plusSeconds(86400),
                                start.plusSeconds(93600),
                                100_000L)));
        var event = new EventEnvelope<>(
                UUID.randomUUID(), "booking.confirmed", Instant.now(), "booking-service", "test", 1, payload);

        consumer.bookingConfirmed(
                new Message(JsonMapper.builder().build().writeValueAsBytes(event), new MessageProperties()));

        verify(recurring).onBookingConfirmed(any(BookingConfirmedEvent.class));
        verify(matching).createAndMatch(any(CreateDispatchRequest.class));
        verify(matching).createPending(any(CreateDispatchRequest.class));
    }
}
