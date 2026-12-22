package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.CaregiverSnapshotRepository;
import vn.homecare.dispatch.repository.ShiftOfferRepository;
import vn.homecare.dispatch.service.WorkLimitService;

class OfferServiceImplTest {
    private final ShiftOfferRepository offers = mock(ShiftOfferRepository.class);
    private final DispatchRequestRepository dispatches = mock(DispatchRequestRepository.class);
    private final OfferServiceImpl service = new OfferServiceImpl(
            offers,
            dispatches,
            mock(CaregiverSnapshotRepository.class),
            mock(WorkLimitService.class),
            mock(OutboxEventRecorder.class),
            mock(AuditEventRecorder.class));

    @Test
    void returnsEmptyOfferListForCaregiverWithoutOffers() {
        UUID caregiverId = UUID.randomUUID();
        when(offers.findByCaregiverIdOrderBySentAtDesc(caregiverId)).thenReturn(List.of());

        assertTrue(service.mine(caregiverId).isEmpty());
    }
}
