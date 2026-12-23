package vn.homecare.caregiver.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.UrgentAvailability;

public interface UrgentAvailabilityRepository extends JpaRepository<UrgentAvailability, UUID> {
    Optional<UrgentAvailability> findByCaregiverId(UUID caregiverId);
}
