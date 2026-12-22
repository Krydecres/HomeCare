package vn.homecare.carerecord.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.MedicationLog;

public interface MedicationLogRepository extends JpaRepository<MedicationLog, UUID> {

    List<MedicationLog> findByVisitId(UUID visitId);
}
