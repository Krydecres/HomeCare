package vn.homecare.carerecord.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.VitalSigns;
import vn.homecare.carerecord.entity.VitalType;

public interface VitalSignsRepository extends JpaRepository<VitalSigns, UUID> {

    List<VitalSigns> findByVisitId(UUID visitId);

    List<VitalSigns> findByCareRecipientIdAndVitalTypeOrderByMeasuredAtDesc(UUID careRecipientId, VitalType vitalType);
}
