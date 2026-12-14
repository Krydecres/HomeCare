package vn.homecare.carerecord.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.CarePlan;
import vn.homecare.carerecord.entity.CarePlanId;

public interface CarePlanRepository extends JpaRepository<CarePlan, CarePlanId> {

    Optional<CarePlan> findByCareRecipientIdAndPlanVersion(UUID careRecipientId, int planVersion);

    Optional<CarePlan> findTopByCareRecipientIdOrderByPlanVersionDesc(UUID careRecipientId);
}
