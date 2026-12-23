package vn.homecare.dispatch.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;

public interface DispatchRequestRepository extends JpaRepository<DispatchRequest, UUID> {
    Optional<DispatchRequest> findByShiftId(UUID shiftId);

    List<DispatchRequest> findBySelectedCaregiverIdAndStatus(UUID caregiverId, DispatchStatus status);

    List<DispatchRequest> findByBookingId(UUID bookingId);

    List<DispatchRequest> findByStatusOrderByStartAtAsc(DispatchStatus status);

    List<DispatchRequest> findByStatusAndNextSearchAtLessThanEqualOrderByStartAtAsc(
            DispatchStatus status, java.time.Instant now);
}
