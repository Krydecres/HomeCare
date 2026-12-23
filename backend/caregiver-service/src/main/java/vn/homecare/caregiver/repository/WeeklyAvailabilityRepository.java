package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.WeeklyAvailability;

public interface WeeklyAvailabilityRepository extends JpaRepository<WeeklyAvailability, UUID> {
    List<WeeklyAvailability> findByCaregiverIdOrderByDayOfWeekAscStartTimeAsc(UUID caregiverId);

    void deleteByCaregiverId(UUID caregiverId);
}
