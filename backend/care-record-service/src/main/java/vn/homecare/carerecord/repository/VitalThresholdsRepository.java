package vn.homecare.carerecord.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.VitalThresholds;
import vn.homecare.carerecord.entity.VitalThresholdsId;
import vn.homecare.carerecord.entity.VitalType;

public interface VitalThresholdsRepository extends JpaRepository<VitalThresholds, VitalThresholdsId> {

    Optional<VitalThresholds> findByCareRecipientIdAndVitalType(UUID careRecipientId, VitalType vitalType);
}
