package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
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
import vn.homecare.dispatch.dto.response.CandidateAssessmentResponse;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.ServiceRequirementResponse;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.repository.BusySlotRepository;
import vn.homecare.dispatch.repository.CaregiverSnapshotRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.ShiftOfferRepository;
import vn.homecare.dispatch.service.OfferService;
import vn.homecare.dispatch.service.WorkLimitService;

class MatchingServiceImplTest {
    private final DispatchRequestRepository dispatchRepository = mock(DispatchRequestRepository.class);
    private final ShiftOfferRepository offers = mock(ShiftOfferRepository.class);
    private final CaregiverCandidateClient caregiverClient = mock(CaregiverCandidateClient.class);
    private final CatalogRequirementClient catalogClient = mock(CatalogRequirementClient.class);
    private final WorkLimitService workLimits = mock(WorkLimitService.class);
    private final MatchingServiceImpl service = new MatchingServiceImpl(
            dispatchRepository,
            offers,
            mock(BusySlotRepository.class),
            mock(CaregiverSnapshotRepository.class),
            caregiverClient,
            catalogClient,
            mock(OfferService.class),
            mock(OutboxEventRecorder.class),
            mock(AuditEventRecorder.class),
            workLimits);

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

    @Test
    void dispatcherAssessmentKeepsHardRequirementsAndExplainsWorkLimit() {
        UUID shiftId = UUID.randomUUID(), serviceId = UUID.randomUUID(), caregiverId = UUID.randomUUID();
        DispatchRequest request = new DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setShiftId(shiftId);
        request.setServiceId(serviceId);
        request.setStartAt(Instant.parse("2027-01-03T10:00:00Z"));
        request.setEndAt(Instant.parse("2027-01-03T12:00:00Z"));
        request.setRequiredSkills(new String[] {"BASIC_ADL"});
        when(dispatchRepository.findByShiftId(shiftId)).thenReturn(Optional.of(request));
        when(catalogClient.getRequirements(serviceId))
                .thenReturn(
                        new ServiceRequirementResponse(serviceId, "CARE", true, "C2", List.of("MEDICAL"), 12, false));
        CandidateResponse candidate = new CandidateResponse(
                caregiverId,
                UUID.randomUUID(),
                "NURSE_MEDICAL",
                "C2",
                null,
                4.8,
                80,
                2,
                90,
                List.of("MEDICAL", "BASIC_ADL"),
                false,
                true,
                true,
                10.8,
                106.6);
        when(caregiverClient.assess(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(new CandidateAssessmentResponse(candidate, List.of())));

        var result = service.assessCandidates(shiftId);

        assertEquals(List.of("WORK_LIMIT_EXCEEDED"), result.getFirst().exclusionReasons());
        org.mockito.ArgumentCaptor<vn.homecare.dispatch.dto.request.CandidateSearchRequest> query =
                org.mockito.ArgumentCaptor.forClass(vn.homecare.dispatch.dto.request.CandidateSearchRequest.class);
        org.mockito.Mockito.verify(caregiverClient).assess(query.capture());
        assertEquals(List.of("MEDICAL", "BASIC_ADL"), query.getValue().requiredSkills());
        assertEquals(true, query.getValue().requiresMedicalLicense());
    }
}
