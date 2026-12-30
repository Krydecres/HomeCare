package vn.homecare.caregiver.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.LeaveRequest;
import vn.homecare.caregiver.entity.LeaveStatus;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, UUID> {
    List<LeaveRequest> findByCaregiverIdOrderByFromAtDesc(UUID caregiverId);

    Optional<LeaveRequest> findFirstByCaregiverIdAndFromAtAndToAtAndStatus(
            UUID caregiverId, Instant fromAt, Instant toAt, LeaveStatus status);
}
