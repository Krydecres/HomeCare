package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.client.BookingShiftClient;
import vn.homecare.dispatch.client.BookingShiftView;
import vn.homecare.dispatch.client.CareContextClient;
import vn.homecare.dispatch.client.CareContextView;
import vn.homecare.dispatch.client.CaregiverAccountClient;
import vn.homecare.dispatch.client.EarningEstimateClient;
import vn.homecare.dispatch.client.EarningEstimateView;
import vn.homecare.dispatch.dto.request.DeclineOfferRequest;
import vn.homecare.dispatch.entity.CaregiverSnapshot;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.ShiftOffer;
import vn.homecare.dispatch.repository.CaregiverSnapshotRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.ShiftOfferRepository;
import vn.homecare.dispatch.service.WorkLimitService;

class OfferServiceImplTest {
    private final ShiftOfferRepository offers = mock(ShiftOfferRepository.class);
    private final DispatchRequestRepository dispatches = mock(DispatchRequestRepository.class);
    private final CaregiverSnapshotRepository snapshots = mock(CaregiverSnapshotRepository.class);
    private final OutboxEventRecorder outbox = mock(OutboxEventRecorder.class);
    private final BookingShiftClient bookingShiftClient = mock(BookingShiftClient.class);
    private final CareContextClient careContextClient = mock(CareContextClient.class);
    private final EarningEstimateClient earningEstimateClient = mock(EarningEstimateClient.class);
    private final CaregiverAccountClient caregiverAccountClient = mock(CaregiverAccountClient.class);
    private final OfferServiceImpl service = new OfferServiceImpl(
            offers,
            dispatches,
            snapshots,
            mock(WorkLimitService.class),
            outbox,
            mock(AuditEventRecorder.class),
            bookingShiftClient,
            careContextClient,
            earningEstimateClient,
            caregiverAccountClient);

    @Test
    void offeredShiftShowsOnlyMinimumPreviewAndEstimatedNetIncome() {
        UUID caregiverId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        ShiftOffer offer = new ShiftOffer();
        offer.setId(UUID.randomUUID());
        offer.setDispatchRequestId(requestId);
        offer.setCaregiverId(caregiverId);
        offer.setStatus(vn.homecare.dispatch.entity.OfferStatus.SENT);
        DispatchRequest request = new DispatchRequest();
        request.setId(requestId);
        request.setShiftId(shiftId);
        request.setBookingId(UUID.randomUUID());
        CaregiverSnapshot snapshot = new CaregiverSnapshot();
        snapshot.setLatitude(10.1);
        snapshot.setLongitude(106.1);
        when(offers.findByCaregiverIdOrderBySentAtDesc(caregiverId)).thenReturn(List.of(offer));
        when(dispatches.findById(requestId)).thenReturn(Optional.of(request));
        when(bookingShiftClient.getShift(shiftId)).thenReturn(new BookingShiftView(recipientId, 200_000, "P01"));
        when(careContextClient.getCareContext(recipientId))
                .thenReturn(new CareContextView(
                        10.0,
                        106.0,
                        true,
                        "HIGH",
                        LocalDate.now(java.time.ZoneOffset.UTC).minusYears(76),
                        "FEMALE",
                        "LIMITED",
                        true,
                        true,
                        true,
                        "P01"));
        when(earningEstimateClient.estimate(200_000, caregiverId))
                .thenReturn(new EarningEstimateView(200_000, 40_000, 8_000, 152_000));
        when(snapshots.findByDispatchRequestIdAndCaregiverId(requestId, caregiverId))
                .thenReturn(Optional.of(snapshot));

        var response = service.mine(caregiverId).getFirst();

        assertEquals("Phường/Xã P01", response.locationSummary());
        assertEquals(76, response.preview().age());
        assertEquals("FEMALE", response.preview().gender());
        assertTrue(response.preview().infectiousPpeRequired());
        assertTrue(response.preview().hasIndoorCamera());
        assertTrue(response.preview().hasPets());
        assertTrue(response.preview().livesAlone());
        assertEquals(152_000, response.preview().netVnd());
    }

    @Test
    void returnsEmptyOfferListForCaregiverWithoutOffers() {
        UUID caregiverId = UUID.randomUUID();
        when(offers.findByCaregiverIdOrderBySentAtDesc(caregiverId)).thenReturn(List.of());

        assertTrue(service.mine(caregiverId).isEmpty());
    }

    @Test
    void safetyDeclineDoesNotCountAgainstAcceptanceRate() {
        UUID caregiverId = UUID.randomUUID();
        UUID offerId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        ShiftOffer offer = new ShiftOffer();
        offer.setId(offerId);
        offer.setCaregiverId(caregiverId);
        offer.setDispatchRequestId(requestId);
        offer.setExpiresAt(Instant.now().plusSeconds(600));
        DispatchRequest request = new DispatchRequest();
        request.setId(requestId);
        request.setShiftId(UUID.randomUUID());
        when(offers.findByIdAndCaregiverId(offerId, caregiverId)).thenReturn(Optional.of(offer));
        when(dispatches.findById(requestId)).thenReturn(Optional.of(request));
        when(offers.findByDispatchRequestIdOrderByScoreDesc(requestId)).thenReturn(List.of(offer));

        service.decline(offerId, caregiverId, new DeclineOfferRequest("SAFETY"));

        assertEquals("SAFETY", offer.getDeclineReason());
        assertTrue(!offer.isCountsTowardsAcceptanceRate());
        verify(offers).save(offer);
    }

    @Test
    void returnsLatestSelectedOfferStatusForCustomer() {
        UUID caregiverId = UUID.randomUUID();
        DispatchRequest request = new DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setSelectedCaregiverId(caregiverId);
        request.setBookingId(UUID.randomUUID());
        ShiftOffer offer = new ShiftOffer();
        offer.setId(UUID.randomUUID());
        offer.setStatus(vn.homecare.dispatch.entity.OfferStatus.DECLINED);
        when(offers.findByDispatchRequestIdAndCaregiverId(request.getId(), caregiverId))
                .thenReturn(Optional.of(offer));

        org.junit.jupiter.api.Assertions.assertEquals(
                "DECLINED", service.selectedFor(request).status());
    }

    @Test
    void acceptedOfferPublishesProfileAndAccountIds() {
        UUID caregiverId = UUID.randomUUID(), accountId = UUID.randomUUID();
        UUID offerId = UUID.randomUUID(), requestId = UUID.randomUUID();
        ShiftOffer offer = new ShiftOffer();
        offer.setId(offerId);
        offer.setDispatchRequestId(requestId);
        offer.setCaregiverId(caregiverId);
        offer.setExpiresAt(Instant.now().plusSeconds(600));
        DispatchRequest request = new DispatchRequest();
        request.setId(requestId);
        request.setShiftId(UUID.randomUUID());
        request.setBookingId(UUID.randomUUID());
        request.setStartAt(Instant.now().plusSeconds(3600));
        request.setEndAt(Instant.now().plusSeconds(7200));
        CaregiverSnapshot snapshot = new CaregiverSnapshot();
        snapshot.setCaregiverAccountId(accountId);
        when(offers.findByIdAndCaregiverId(offerId, caregiverId)).thenReturn(Optional.of(offer));
        when(dispatches.findById(requestId)).thenReturn(Optional.of(request));
        when(snapshots.findByDispatchRequestIdAndCaregiverId(requestId, caregiverId))
                .thenReturn(Optional.of(snapshot));
        when(offers.findByDispatchRequestIdOrderByScoreDesc(any())).thenReturn(List.of());
        when(bookingShiftClient.getShift(request.getShiftId()))
                .thenReturn(new BookingShiftView(UUID.randomUUID(), 200_000, "P01"));
        when(caregiverAccountClient.canReceive(accountId)).thenReturn(true);

        service.accept(offerId, caregiverId);

        ArgumentCaptor<Map> payload = ArgumentCaptor.forClass(Map.class);
        verify(outbox).record(eq("DispatchRequest"), any(), eq("dispatch.assigned"), payload.capture());
        org.junit.jupiter.api.Assertions.assertEquals(
                caregiverId, payload.getValue().get("caregiverId"));
        org.junit.jupiter.api.Assertions.assertEquals(
                accountId, payload.getValue().get("caregiverAccountId"));

        when(caregiverAccountClient.canReceive(accountId)).thenReturn(false);
        offer.setStatus(vn.homecare.dispatch.entity.OfferStatus.SENT);
        request.setStatus(vn.homecare.dispatch.entity.DispatchStatus.OFFERED);
        var blocked = assertThrows(
                vn.homecare.common.exception.BusinessException.class, () -> service.accept(offerId, caregiverId));
        assertEquals("CAREGIVER_RECEIVING_BLOCKED", blocked.getErrorCode());
    }

    @Test
    void hardShiftOfferIncludesPlatformFundedTenPercentBonus() {
        UUID shiftId = UUID.randomUUID(), caregiverId = UUID.randomUUID();
        DispatchRequest request = new DispatchRequest();
        request.setId(UUID.randomUUID());
        request.setShiftId(shiftId);
        request.setBookingId(UUID.randomUUID());
        request.setSearchTier(5);
        vn.homecare.dispatch.dto.response.CandidateResponse candidate =
                mock(vn.homecare.dispatch.dto.response.CandidateResponse.class);
        when(candidate.caregiverId()).thenReturn(caregiverId);
        when(candidate.matchScore()).thenReturn(80.0);
        when(bookingShiftClient.getShift(shiftId)).thenReturn(new BookingShiftView(UUID.randomUUID(), 200_000, "P01"));
        when(offers.findByDispatchRequestIdAndCaregiverId(request.getId(), caregiverId))
                .thenReturn(Optional.empty());
        when(offers.save(any())).thenAnswer(invocation -> {
            ShiftOffer saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        service.send(request, candidate, Instant.now().plusSeconds(600));

        ArgumentCaptor<ShiftOffer> saved = ArgumentCaptor.forClass(ShiftOffer.class);
        verify(offers).save(saved.capture());
        assertEquals(20_000, saved.getValue().getIncentiveVnd());
        ArgumentCaptor<Map> payload = ArgumentCaptor.forClass(Map.class);
        verify(outbox).record(eq("ShiftOffer"), any(), eq("offer.sent"), payload.capture());
        assertEquals(20_000L, payload.getValue().get("incentiveVnd"));
    }
}
