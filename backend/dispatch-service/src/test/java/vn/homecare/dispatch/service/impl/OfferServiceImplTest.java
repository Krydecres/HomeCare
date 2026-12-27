package vn.homecare.dispatch.service.impl;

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
import vn.homecare.common.outbox.OutboxEventRecorder;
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
    private final OfferServiceImpl service = new OfferServiceImpl(
            offers, dispatches, snapshots, mock(WorkLimitService.class), outbox, mock(AuditEventRecorder.class));

    @Test
    void returnsEmptyOfferListForCaregiverWithoutOffers() {
        UUID caregiverId = UUID.randomUUID();
        when(offers.findByCaregiverIdOrderBySentAtDesc(caregiverId)).thenReturn(List.of());

        assertTrue(service.mine(caregiverId).isEmpty());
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

        service.accept(offerId, caregiverId);

        ArgumentCaptor<Map> payload = ArgumentCaptor.forClass(Map.class);
        verify(outbox).record(eq("DispatchRequest"), any(), eq("dispatch.assigned"), payload.capture());
        org.junit.jupiter.api.Assertions.assertEquals(
                caregiverId, payload.getValue().get("caregiverId"));
        org.junit.jupiter.api.Assertions.assertEquals(
                accountId, payload.getValue().get("caregiverAccountId"));
    }
}
