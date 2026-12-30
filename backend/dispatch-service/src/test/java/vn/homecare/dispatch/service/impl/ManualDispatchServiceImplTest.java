package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.dto.request.DispatchQueueRequest;
import vn.homecare.dispatch.dto.request.ManualAssignRequest;
import vn.homecare.dispatch.dto.response.CandidateAssessmentResponse;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.repository.CaregiverSnapshotRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.ManualAssignmentRepository;
import vn.homecare.dispatch.service.MatchingService;
import vn.homecare.dispatch.service.OfferService;
import vn.homecare.dispatch.service.WorkLimitService;

class ManualDispatchServiceImplTest {
    private final DispatchRequestRepository dispatchRepository = mock(DispatchRequestRepository.class);
    private final MatchingService matching = mock(MatchingService.class);
    private final OutboxEventRecorder outbox = mock(OutboxEventRecorder.class);
    private final ManualDispatchServiceImpl service = new ManualDispatchServiceImpl(
            dispatchRepository,
            mock(CaregiverSnapshotRepository.class),
            mock(ManualAssignmentRepository.class),
            matching,
            mock(OfferService.class),
            mock(WorkLimitService.class),
            outbox,
            mock(AuditEventRecorder.class));

    @Test
    void returnsEmptyQueueWhenNoDispatchRequestsExist() {
        when(dispatchRepository.findAll()).thenReturn(List.of());

        assertTrue(service.queue(new DispatchQueueRequest(null, null, 0, 20)).isEmpty());
    }

    @Test
    void defaultQueueExcludesAssignedShiftsAndSortsByStart() {
        DispatchRequest later = new DispatchRequest();
        later.setId(UUID.randomUUID());
        later.setShiftId(UUID.randomUUID());
        later.setStatus(vn.homecare.dispatch.entity.DispatchStatus.NO_MATCH);
        later.setStartAt(Instant.parse("2027-01-03T10:00:00Z"));
        DispatchRequest earlier = new DispatchRequest();
        earlier.setId(UUID.randomUUID());
        earlier.setShiftId(UUID.randomUUID());
        earlier.setStatus(vn.homecare.dispatch.entity.DispatchStatus.SEARCHING);
        earlier.setStartAt(Instant.parse("2027-01-02T10:00:00Z"));
        DispatchRequest manual = new DispatchRequest();
        manual.setId(UUID.randomUUID());
        manual.setShiftId(UUID.randomUUID());
        manual.setStatus(vn.homecare.dispatch.entity.DispatchStatus.MANUAL);
        manual.setStartAt(Instant.parse("2027-01-02T12:00:00Z"));
        DispatchRequest assigned = new DispatchRequest();
        assigned.setId(UUID.randomUUID());
        assigned.setShiftId(UUID.randomUUID());
        assigned.setStatus(vn.homecare.dispatch.entity.DispatchStatus.ASSIGNED);
        assigned.setStartAt(Instant.parse("2027-01-01T10:00:00Z"));
        when(dispatchRepository.findAll()).thenReturn(List.of(later, assigned, manual, earlier));
        org.junit.jupiter.api.Assertions.assertEquals(
                List.of(earlier.getShiftId(), manual.getShiftId(), later.getShiftId()),
                service.queue(new DispatchQueueRequest(null, null, 0, 20)).stream()
                        .map(vn.homecare.dispatch.dto.response.DispatchQueueItemResponse::shiftId)
                        .toList());
    }

    @Test
    void dispatcherCandidateIncludesCoordinatesForMap() {
        UUID shiftId = UUID.randomUUID();
        when(matching.assessCandidates(shiftId))
                .thenReturn(List.of(new CandidateAssessmentResponse(
                        new CandidateResponse(
                                UUID.randomUUID(),
                                UUID.randomUUID(),
                                "CAREGIVER",
                                "C2",
                                null,
                                4.8,
                                80,
                                2.0,
                                90.0,
                                List.of(),
                                false,
                                true,
                                true,
                                10.8,
                                106.6),
                        List.of())));

        var candidate = service.candidates(shiftId).getFirst();

        org.junit.jupiter.api.Assertions.assertEquals(10.8, candidate.latitude());
        org.junit.jupiter.api.Assertions.assertEquals(106.6, candidate.longitude());
    }

    @Test
    void manualAssignmentPublishesProfileAndAccountIds() {
        UUID shiftId = UUID.randomUUID(), caregiverId = UUID.randomUUID(), accountId = UUID.randomUUID();
        DispatchRequest request = new DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setShiftId(shiftId);
        request.setBookingId(UUID.randomUUID());
        request.setStartAt(Instant.now().plusSeconds(3600));
        request.setEndAt(Instant.now().plusSeconds(7200));
        CandidateResponse candidate = new CandidateResponse(
                caregiverId, accountId, "NURSE", "C1", null, 5, 100, 1, 90, List.of(), false, true, true, 10.8, 106.6);
        when(dispatchRepository.findByShiftId(shiftId)).thenReturn(Optional.of(request));
        when(matching.assessCandidates(shiftId))
                .thenReturn(List.of(new CandidateAssessmentResponse(candidate, List.of())));

        service.assign(
                shiftId, UUID.randomUUID(), new ManualAssignRequest(caregiverId, "Xác nhận qua điện thoại", true));

        ArgumentCaptor<Map> payload = ArgumentCaptor.forClass(Map.class);
        verify(outbox).record(eq("DispatchRequest"), any(), eq("dispatch.assigned"), payload.capture());
        org.junit.jupiter.api.Assertions.assertEquals(
                caregiverId, payload.getValue().get("caregiverId"));
        org.junit.jupiter.api.Assertions.assertEquals(
                accountId, payload.getValue().get("caregiverAccountId"));
    }

    @Test
    void rejectedCandidateIsVisibleWithReasonButCannotBeAssigned() {
        UUID shiftId = UUID.randomUUID(), caregiverId = UUID.randomUUID();
        DispatchRequest request = new DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setShiftId(shiftId);
        CandidateResponse candidate = new CandidateResponse(
                caregiverId,
                UUID.randomUUID(),
                "CAREGIVER",
                "C1",
                null,
                4.0,
                70,
                2.0,
                60.0,
                List.of(),
                false,
                true,
                true,
                10.8,
                106.6);
        when(dispatchRepository.findByShiftId(shiftId)).thenReturn(Optional.of(request));
        when(matching.assessCandidates(shiftId))
                .thenReturn(List.of(new CandidateAssessmentResponse(candidate, List.of("REQUIRED_SKILL_MISSING"))));

        var shown = service.candidates(shiftId).getFirst();
        org.junit.jupiter.api.Assertions.assertEquals(List.of("REQUIRED_SKILL_MISSING"), shown.exclusionReasons());
        org.junit.jupiter.api.Assertions.assertNull(shown.latitude());
        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.assign(shiftId, UUID.randomUUID(), new ManualAssignRequest(caregiverId, "Test", true)));
        org.junit.jupiter.api.Assertions.assertEquals("CAREGIVER_NOT_ELIGIBLE", error.getErrorCode());
    }
}
