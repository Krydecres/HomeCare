package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.dto.request.DispatchQueueRequest;
import vn.homecare.dispatch.repository.CaregiverSnapshotRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.ManualAssignmentRepository;
import vn.homecare.dispatch.service.MatchingService;
import vn.homecare.dispatch.service.OfferService;
import vn.homecare.dispatch.service.WorkLimitService;

class ManualDispatchServiceImplTest {
    private final DispatchRequestRepository dispatchRepository = mock(DispatchRequestRepository.class);
    private final ManualDispatchServiceImpl service = new ManualDispatchServiceImpl(
            dispatchRepository,
            mock(CaregiverSnapshotRepository.class),
            mock(ManualAssignmentRepository.class),
            mock(MatchingService.class),
            mock(OfferService.class),
            mock(WorkLimitService.class),
            mock(OutboxEventRecorder.class),
            mock(AuditEventRecorder.class));

    @Test
    void returnsEmptyQueueWhenNoDispatchRequestsExist() {
        when(dispatchRepository.findAll()).thenReturn(List.of());

        assertTrue(service.queue(new DispatchQueueRequest(null, null, 0, 20)).isEmpty());
    }
}
