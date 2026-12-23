package vn.homecare.dispatch.service.impl;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.dispatch.dto.request.DispatchDashboardRequest;
import vn.homecare.dispatch.dto.response.DispatchDashboardResponse;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.service.DispatchDashboardService;

@Service
public class DispatchDashboardServiceImpl implements DispatchDashboardService {
    private final DispatchRequestRepository dispatchRepository;

    public DispatchDashboardServiceImpl(DispatchRequestRepository dispatchRepository) {
        this.dispatchRepository = dispatchRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public DispatchDashboardResponse dashboard(DispatchDashboardRequest query) {
        var rows = dispatchRepository.findAll().stream()
                .filter(r -> query.from() == null || !r.getCreatedAt().isBefore(query.from()))
                .filter(r -> query.to() == null || r.getCreatedAt().isBefore(query.to()))
                .toList();
        return new DispatchDashboardResponse(
                rows.stream()
                        .filter(r -> r.getStatus() == DispatchStatus.SEARCHING)
                        .count(),
                rows.stream()
                        .filter(r -> r.getStatus() == DispatchStatus.OFFERED)
                        .count(),
                rows.stream()
                        .filter(r -> r.getStatus() == DispatchStatus.ASSIGNED)
                        .count(),
                rows.stream()
                        .filter(r -> r.getStatus() == DispatchStatus.NO_MATCH)
                        .count(),
                rows.stream()
                        .filter(v -> v.isUrgent() && v.getStatus() != DispatchStatus.ASSIGNED)
                        .count(),
                Instant.now());
    }
}
