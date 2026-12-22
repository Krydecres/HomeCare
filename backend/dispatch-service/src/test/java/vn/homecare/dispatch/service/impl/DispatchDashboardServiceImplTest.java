package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.homecare.dispatch.dto.request.DispatchDashboardRequest;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.repository.DispatchRequestRepository;

class DispatchDashboardServiceImplTest {

    private final DispatchRequestRepository dispatchRepository = mock(DispatchRequestRepository.class);
    private final DispatchDashboardServiceImpl service = new DispatchDashboardServiceImpl(dispatchRepository);

    @Test
    void countsStatusesAndUrgentOpenRequestsInsideRequestedWindow() {
        Instant from = Instant.parse("2026-12-16T00:00:00Z");
        Instant to = from.plusSeconds(24 * 60 * 60L);
        when(dispatchRepository.findAll())
                .thenReturn(List.of(
                        request(DispatchStatus.SEARCHING, true, from.plusSeconds(1)),
                        request(DispatchStatus.OFFERED, true, from.plusSeconds(2)),
                        request(DispatchStatus.ASSIGNED, true, from.plusSeconds(3)),
                        request(DispatchStatus.NO_MATCH, false, from.plusSeconds(4)),
                        request(DispatchStatus.SEARCHING, true, to)));

        var result = service.dashboard(new DispatchDashboardRequest(from, to));

        assertEquals(1, result.searching());
        assertEquals(1, result.offered());
        assertEquals(1, result.assigned());
        assertEquals(1, result.noMatch());
        assertEquals(2, result.urgent());
    }

    private static DispatchRequest request(DispatchStatus status, boolean urgent, Instant createdAt) {
        DispatchRequest request = new DispatchRequest();
        request.setStatus(status);
        request.setUrgent(urgent);
        request.setCreatedAt(createdAt);
        return request;
    }
}
