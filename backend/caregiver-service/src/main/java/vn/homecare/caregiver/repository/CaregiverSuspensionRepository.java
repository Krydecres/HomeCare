package vn.homecare.caregiver.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.CaregiverSuspension;

public interface CaregiverSuspensionRepository extends JpaRepository<CaregiverSuspension, UUID> {
    Optional<CaregiverSuspension> findFirstByCaregiverIdOrderBySuspendedAtDesc(UUID caregiverId);
}
