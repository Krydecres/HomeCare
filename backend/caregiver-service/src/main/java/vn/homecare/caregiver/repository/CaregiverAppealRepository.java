package vn.homecare.caregiver.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.CaregiverAppeal;

public interface CaregiverAppealRepository extends JpaRepository<CaregiverAppeal, UUID> {
    boolean existsBySuspensionId(UUID suspensionId);

    Optional<CaregiverAppeal> findFirstByCaregiverIdOrderByCreatedAtDesc(UUID caregiverId);
}
