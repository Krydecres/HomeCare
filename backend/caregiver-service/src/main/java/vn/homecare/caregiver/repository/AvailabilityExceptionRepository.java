package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.AvailabilityException;

public interface AvailabilityExceptionRepository extends JpaRepository<AvailabilityException, UUID> {
    List<AvailabilityException> findByCaregiverIdOrderByOnDateAsc(UUID caregiverId);
}
