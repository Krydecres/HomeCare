package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.client.CaregiverCandidateClient;
import vn.homecare.dispatch.client.CatalogRequirementClient;
import vn.homecare.dispatch.client.PartnerApproverClient;
import vn.homecare.dispatch.dto.request.CandidateSearchRequest;
import vn.homecare.dispatch.dto.request.CreateDispatchRequest;
import vn.homecare.dispatch.dto.response.CandidateAssessmentResponse;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.ServiceRequirementResponse;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;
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
    private final PartnerApproverClient partnerApproverClient = mock(PartnerApproverClient.class);
    private final CatalogRequirementClient catalogClient = mock(CatalogRequirementClient.class);
    private final WorkLimitService workLimits = mock(WorkLimitService.class);
    private final OutboxEventRecorder outbox = mock(OutboxEventRecorder.class);
    private final MatchingServiceImpl service = new MatchingServiceImpl(
            dispatchRepository,
            offers,
            mock(BusySlotRepository.class),
            mock(CaregiverSnapshotRepository.class),
            caregiverClient,
            partnerApproverClient,
            catalogClient,
            mock(OfferService.class),
            outbox,
            mock(AuditEventRecorder.class),
            workLimits);

    @Test
    void leavingRecurringChainCancelsOnlyDepartingCaregiversOpenOffer() {
        UUID bookingId = UUID.randomUUID();
        UUID departed = UUID.randomUUID();
        DispatchRequest request = new DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setShiftId(UUID.randomUUID());
        request.setBookingId(bookingId);
        request.setStartAt(Instant.now().plusSeconds(8 * 86400L));
        request.setStatus(DispatchStatus.OFFERED);
        var departingOffer = new vn.homecare.dispatch.entity.ShiftOffer();
        departingOffer.setCaregiverId(departed);
        departingOffer.setStatus(vn.homecare.dispatch.entity.OfferStatus.SENT);
        var otherOffer = new vn.homecare.dispatch.entity.ShiftOffer();
        otherOffer.setCaregiverId(UUID.randomUUID());
        otherOffer.setStatus(vn.homecare.dispatch.entity.OfferStatus.SENT);
        when(dispatchRepository.findByBookingId(bookingId)).thenReturn(List.of(request));
        when(offers.findByDispatchRequestIdOrderByScoreDesc(request.getId()))
                .thenReturn(List.of(departingOffer, otherOffer));

        service.blockCaregiverForBooking(bookingId, departed, null);

        assertEquals(vn.homecare.dispatch.entity.OfferStatus.CANCELLED, departingOffer.getStatus());
        assertEquals(vn.homecare.dispatch.entity.OfferStatus.SENT, otherOffer.getStatus());
        assertEquals(departed, request.getBlockedCaregiverIds()[0]);
        verify(offers).save(departingOffer);
    }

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
                mock(PartnerApproverClient.class),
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
                true,
                null,
                null);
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
                java.util.List.of(),
                "21550");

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

    @Test
    void exhaustedSearchExpandsRadiusThenQueuesManualDispatchWithoutRelaxingHardFilters() {
        UUID requestId = UUID.randomUUID(), serviceId = UUID.randomUUID();
        DispatchRequest request = new DispatchRequest();
        request.setId(requestId);
        request.setShiftId(UUID.randomUUID());
        request.setBookingId(UUID.randomUUID());
        request.setServiceId(serviceId);
        request.setServiceCode("MEDICAL");
        UUID partnerOrgId = UUID.randomUUID();
        UUID partnerAccountId = UUID.randomUUID();
        request.setPartnerOrgId(partnerOrgId);
        request.setStartAt(Instant.now().plusSeconds(24 * 3600));
        request.setEndAt(request.getStartAt().plusSeconds(3600));
        request.setSearchDeadlineAt(Instant.now().plusSeconds(22 * 3600));
        request.setNextSearchAt(Instant.now().minusSeconds(1));
        request.setRadiusKm(5);
        request.setRequiredSkills(new String[] {"MEDICAL"});
        when(dispatchRepository.findById(requestId)).thenReturn(Optional.of(request));
        when(catalogClient.getRequirements(serviceId))
                .thenReturn(new ServiceRequirementResponse(serviceId, "MEDICAL", true, "C2", List.of(), 12, false));
        when(caregiverClient.search(org.mockito.ArgumentMatchers.any())).thenReturn(List.of());
        when(partnerApproverClient.approverAccountIds(partnerOrgId)).thenReturn(List.of(partnerAccountId));

        service.retry(requestId);

        var queries = org.mockito.ArgumentCaptor.forClass(CandidateSearchRequest.class);
        verify(caregiverClient, times(5)).search(queries.capture());
        assertEquals(
                List.of(5, 10, 20, 20, 20),
                queries.getAllValues().stream()
                        .map(CandidateSearchRequest::radiusKm)
                        .toList());
        assertEquals(true, queries.getAllValues().stream().allMatch(CandidateSearchRequest::requiresMedicalLicense));
        assertEquals(
                true,
                queries.getAllValues().stream().allMatch(q -> q.requiredSkills().contains("MEDICAL")));
        assertEquals(DispatchStatus.MANUAL, request.getStatus());
        assertEquals(6, request.getSearchTier());
        verify(partnerApproverClient).approverAccountIds(partnerOrgId);
        @SuppressWarnings("unchecked")
        var payload = org.mockito.ArgumentCaptor.forClass(Map.class);
        verify(outbox)
                .record(
                        org.mockito.ArgumentMatchers.eq("DispatchRequest"),
                        org.mockito.ArgumentMatchers.eq(requestId),
                        org.mockito.ArgumentMatchers.eq("dispatch.manual-escalated"),
                        payload.capture());
        assertEquals(List.of(partnerAccountId), payload.getValue().get("partnerAccountIds"));
    }

    @Test
    void alternativeAvailabilityUsesRealCandidateSearchAndWorkLimits() {
        DispatchRequest request = new DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setShiftId(UUID.randomUUID());
        request.setServiceId(UUID.randomUUID());
        request.setServiceCode("CARE");
        request.setStartAt(Instant.now().plusSeconds(3600));
        request.setEndAt(Instant.now().plusSeconds(7200));
        when(dispatchRepository.findByShiftId(request.getShiftId())).thenReturn(Optional.of(request));
        when(catalogClient.getRequirements(request.getServiceId()))
                .thenReturn(new ServiceRequirementResponse(
                        request.getServiceId(), "CARE", false, "C1", List.of(), 12, false));
        var eligible = candidate();
        var overworked = candidate();
        when(caregiverClient.search(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(eligible, overworked));
        Instant from = request.getStartAt().plusSeconds(7200);
        Instant to = request.getEndAt().plusSeconds(7200);
        when(workLimits.isEligible(eligible.caregiverId(), from, to)).thenReturn(true);

        assertEquals(1, service.countAvailable(request.getShiftId(), from, to));
        var query = org.mockito.ArgumentCaptor.forClass(CandidateSearchRequest.class);
        verify(caregiverClient).search(query.capture());
        assertEquals(from, query.getValue().startAt());
        assertEquals(to, query.getValue().endAt());
    }

    @Test
    void offeredShiftStopsAtDeadlineAndWithdrawsPendingOffer() {
        DispatchRequest request = new DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setShiftId(UUID.randomUUID());
        request.setBookingId(UUID.randomUUID());
        request.setServiceId(UUID.randomUUID());
        request.setStartAt(Instant.now().plusSeconds(3600));
        request.setSearchDeadlineAt(Instant.now().minusSeconds(1));
        request.setStatus(DispatchStatus.OFFERED);
        var offer = new vn.homecare.dispatch.entity.ShiftOffer();
        offer.setStatus(vn.homecare.dispatch.entity.OfferStatus.SENT);
        when(dispatchRepository.findByStatusInAndSearchDeadlineAtLessThanEqual(
                        org.mockito.ArgumentMatchers.anyList(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(request));
        when(offers.findByDispatchRequestIdOrderByScoreDesc(request.getId())).thenReturn(List.of(offer));

        service.expireOffersAndRetrySearching();

        assertEquals(DispatchStatus.NO_MATCH, request.getStatus());
        assertEquals(vn.homecare.dispatch.entity.OfferStatus.CANCELLED, offer.getStatus());
        verify(workLimits).release(request.getShiftId());
        verify(outbox)
                .record(
                        org.mockito.ArgumentMatchers.eq("DispatchRequest"),
                        org.mockito.ArgumentMatchers.eq(request.getId()),
                        org.mockito.ArgumentMatchers.eq("dispatch.no-match"),
                        org.mockito.ArgumentMatchers.any());
    }

    @Test
    void manualQueueReachesNoMatchAtDeadlineOnlyOnce() {
        DispatchRequest request = new DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setShiftId(UUID.randomUUID());
        request.setBookingId(UUID.randomUUID());
        request.setServiceId(UUID.randomUUID());
        request.setStartAt(Instant.now().plusSeconds(3600));
        request.setWardCode("21550");
        request.setStatus(DispatchStatus.MANUAL);
        UUID previousCaregiverId = UUID.randomUUID();
        request.setReplacementRequested(true);
        request.setReplacementCaregiverId(previousCaregiverId);
        request.setSearchDeadlineAt(Instant.now().minusSeconds(1));
        when(dispatchRepository.findById(request.getId())).thenReturn(Optional.of(request));

        service.retry(request.getId());
        service.retry(request.getId());

        assertEquals(DispatchStatus.NO_MATCH, request.getStatus());
        @SuppressWarnings("unchecked")
        var noMatchPayload = org.mockito.ArgumentCaptor.forClass(Map.class);
        verify(outbox)
                .record(
                        org.mockito.ArgumentMatchers.eq("DispatchRequest"),
                        org.mockito.ArgumentMatchers.eq(request.getId()),
                        org.mockito.ArgumentMatchers.eq("dispatch.no-match"),
                        noMatchPayload.capture());
        assertEquals(true, noMatchPayload.getValue().get("replacementRequested"));
        assertEquals(previousCaregiverId, noMatchPayload.getValue().get("previousCaregiverId"));
        assertEquals("21550", noMatchPayload.getValue().get("wardCode"));
        assertEquals(request.getServiceId(), noMatchPayload.getValue().get("careServiceId"));
    }
}
