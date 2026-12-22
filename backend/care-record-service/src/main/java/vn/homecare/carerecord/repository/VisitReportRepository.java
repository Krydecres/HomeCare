package vn.homecare.carerecord.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.VisitReport;

public interface VisitReportRepository extends JpaRepository<VisitReport, UUID> {

    Optional<VisitReport> findByVisitId(UUID visitId);
}
