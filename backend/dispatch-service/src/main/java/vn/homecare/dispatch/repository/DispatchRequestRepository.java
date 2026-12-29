package vn.homecare.dispatch.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;

public interface DispatchRequestRepository extends JpaRepository<DispatchRequest, UUID> {
    @org.springframework.data.jpa.repository.Query(
            value = "select primary_caregiver_id from dispatch_preferences where booking_id = ?1",
            nativeQuery = true)
    Optional<UUID> findPrimaryByBookingId(UUID bookingId);

    @org.springframework.data.jpa.repository.Query(
            value = "select backup_caregiver_id from dispatch_preferences where booking_id = ?1",
            nativeQuery = true)
    Optional<UUID> findBackupByBookingId(UUID bookingId);

    Optional<DispatchRequest> findByShiftId(UUID shiftId);

    List<DispatchRequest> findBySelectedCaregiverIdAndStatus(UUID caregiverId, DispatchStatus status);

    List<DispatchRequest> findByBookingId(UUID bookingId);

    List<DispatchRequest> findByStatusOrderByStartAtAsc(DispatchStatus status);

    List<DispatchRequest> findByStatusInAndSearchDeadlineAtLessThanEqual(
            List<DispatchStatus> statuses, java.time.Instant deadline);

    List<DispatchRequest> findByStatusAndNextSearchAtLessThanEqualOrderByStartAtAsc(
            DispatchStatus status, java.time.Instant now);
}
