package vn.homecare.caregiver.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.TrainingProgress;

public interface TrainingProgressRepository extends JpaRepository<TrainingProgress, UUID> {
    Optional<TrainingProgress> findByCaregiverIdAndCourseCodeAndCourseVersion(
            UUID caregiverId, String code, int version);

    Optional<TrainingProgress> findFirstByCaregiverIdAndCourseCodeOrderByCourseVersionDesc(
            UUID caregiverId, String code);
}
