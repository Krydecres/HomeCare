package vn.homecare.caregiver.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.LicenseRecheckRun;

public interface LicenseRecheckRunRepository extends JpaRepository<LicenseRecheckRun, UUID> {
    boolean existsByQuarterKey(String quarterKey);
}
