package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.client.CaregiverCandidateClient;
import vn.homecare.dispatch.client.CatalogRequirementClient;
import vn.homecare.dispatch.dto.request.CreateDispatchRequest;
import vn.homecare.dispatch.repository.BusySlotRepository;
import vn.homecare.dispatch.repository.CaregiverSnapshotRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.ShiftOfferRepository;
import vn.homecare.dispatch.service.OfferService;
import vn.homecare.dispatch.service.WorkLimitService;

class MatchingServiceImplTest {
    private final DispatchRequestRepository dispatchRepository = mock(DispatchRequestRepository.class);
    private final ShiftOfferRepository offers = mock(ShiftOfferRepository.class);
    private final MatchingServiceImpl service = new MatchingServiceImpl(
            dispatchRepository,
            offers,
            mock(BusySlotRepository.class),
            mock(CaregiverSnapshotRepository.class),
            mock(CaregiverCandidateClient.class),
            mock(CatalogRequirementClient.class),
            mock(OfferService.class),
            mock(OutboxEventRecorder.class),
            mock(AuditEventRecorder.class),
            mock(WorkLimitService.class));

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"true,true", "true,false", "false,true", "false,false"})
    void prefersBackupOnlyWhenEligible(boolean available, boolean fromEvent) {
        var client = mock(CaregiverCandidateClient.class);
        var catalog = mock(CatalogRequirementClient.class);
        var limits = mock(WorkLimitService.class);
        var sender = mock(OfferService.class);
        var matching = new MatchingServiceImpl(
                dispatchRepository,
                offers,
                mock(BusySlotRepository.class),
                mock(CaregiverSnapshotRepository.class),
                client,
                catalog,
                sender,
                mock(OutboxEventRecorder.class),
                mock(AuditEventRecorder.class),
                limits);
        var request = new vn.homecare.dispatch.entity.DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setShiftId(UUID.randomUUID());
        request.setBookingId(UUID.randomUUID());
        request.setServiceId(UUID.randomUUID());
        request.setStartAt(Instant.now().plusSeconds(86400));
        request.setEndAt(request.getStartAt().plusSeconds(3600));
        when(dispatchRepository.findByShiftId(request.getShiftId())).thenReturn(Optional.of(request));
        when(catalog.getRequirements(request.getServiceId()))
                .thenReturn(new vn.homecare.dispatch.dto.response.ServiceRequirementResponse(
                        request.getServiceId(), "CARE", false, "C1", java.util.List.of(), 12, false));
        var first = candidate();
        var backup = candidate();
        when(client.search(org.mockito.ArgumentMatchers.any())).thenReturn(java.util.List.of(first, backup));
        when(limits.isEligible(first.caregiverId(), request.getStartAt(), request.getEndAt()))
                .thenReturn(true);
        when(limits.isEligible(backup.caregiverId(), request.getStartAt(), request.getEndAt()))
                .thenReturn(available);
        if (!fromEvent)
            when(dispatchRepository.findBackupByBookingId(request.getBookingId()))
                    .thenReturn(Optional.of(backup.caregiverId()));
        matching.replace(request.getShiftId(), "CAREGIVER_CANCELLED", fromEvent ? backup.caregiverId() : null);
        org.mockito.Mockito.verify(sender)
                .send(
                        org.mockito.ArgumentMatchers.eq(request),
                        org.mockito.ArgumentMatchers.eq(available ? backup : first),
                        org.mockito.ArgumentMatchers.any());
    }

    private vn.homecare.dispatch.dto.response.CandidateResponse candidate() {
        return new vn.homecare.dispatch.dto.response.CandidateResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "CAREGIVER",
                "C1",
                null,
                5,
                100,
                1,
                90,
                java.util.List.of(),
                false,
                true,
                true);
    }

    @Test
    void rejectsShiftOverTwelveHoursBeforePersistingOrMatching() {
        Instant start = Instant.parse("2026-12-20T00:00:00Z");
        UUID shiftId = UUID.randomUUID();
        when(dispatchRepository.findByShiftId(shiftId)).thenReturn(Optional.empty());
        var input = new CreateDispatchRequest(
                shiftId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "CARE",
                start,
                start.plusSeconds(12 * 60 * 60L + 1),
                10,
                106,
                false,
                null,
                java.util.List.of(),
                false,
                false,
                false,
                false,
                java.util.List.of());

        BusinessException error = assertThrows(BusinessException.class, () -> service.createAndMatch(input));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals("SHIFT_HOURS_LIMIT", error.getErrorCode());
        verifyNoInteractions(offers);
    }
}
