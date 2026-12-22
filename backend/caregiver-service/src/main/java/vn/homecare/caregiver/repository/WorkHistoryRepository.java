package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.WorkHistory;

public interface WorkHistoryRepository extends JpaRepository<WorkHistory, UUID> {
    List<WorkHistory> findByCaregiverId(UUID caregiverId);
}
