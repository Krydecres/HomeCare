package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.TrainingCourse;

public interface TrainingCourseRepository extends JpaRepository<TrainingCourse, UUID> {
    List<TrainingCourse> findByActiveTrueOrderByCourseCodeAscCourseVersionDesc();

    Optional<TrainingCourse> findFirstByCourseCodeAndActiveTrueOrderByCourseVersionDesc(String code);

    Optional<TrainingCourse> findFirstByCourseCodeOrderByCourseVersionDesc(String code);
}
