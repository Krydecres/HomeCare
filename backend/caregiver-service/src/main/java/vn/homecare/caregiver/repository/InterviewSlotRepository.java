package vn.homecare.caregiver.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.InterviewSlot;

public interface InterviewSlotRepository extends JpaRepository<InterviewSlot, UUID> {
    List<InterviewSlot> findByStatusAndStartsAtAfterOrderByStartsAtAsc(String status, Instant now);

    Optional<InterviewSlot> findByIdAndStatus(UUID id, String status);
}
