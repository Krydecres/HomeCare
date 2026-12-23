package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.CaregiverSkill;

public interface CaregiverSkillRepository extends JpaRepository<CaregiverSkill, UUID> {
    List<CaregiverSkill> findByCaregiverId(UUID caregiverId);

    java.util.Optional<CaregiverSkill> findByCaregiverIdAndSkillCode(UUID caregiverId, String skillCode);
}
