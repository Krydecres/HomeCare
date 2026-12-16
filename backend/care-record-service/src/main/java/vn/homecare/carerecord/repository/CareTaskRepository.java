package vn.homecare.carerecord.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.CareTask;

public interface CareTaskRepository extends JpaRepository<CareTask, UUID> {

    List<CareTask> findByCarePlanIdAndCarePlanVersion(UUID carePlanId, int carePlanVersion);
}
