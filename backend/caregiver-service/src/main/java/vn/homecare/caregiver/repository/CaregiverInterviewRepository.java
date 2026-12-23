package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.CaregiverInterview;

public interface CaregiverInterviewRepository extends JpaRepository<CaregiverInterview, UUID> {
    Optional<CaregiverInterview> findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(UUID caregiverId, String status);

    Optional<CaregiverInterview> findByCaregiverIdAndSlotId(UUID caregiverId, UUID slotId);

    List<CaregiverInterview> findByStatusOrderByCreatedAtAsc(String status);
}
