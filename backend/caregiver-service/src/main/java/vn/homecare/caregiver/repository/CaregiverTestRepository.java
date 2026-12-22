package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.CaregiverTest;

public interface CaregiverTestRepository extends JpaRepository<CaregiverTest, UUID> {
    List<CaregiverTest> findByActiveTrueOrderByTestCodeAscTestVersionDesc();

    Optional<CaregiverTest> findFirstByTestCodeAndActiveTrueOrderByTestVersionDesc(String testCode);

    Optional<CaregiverTest> findFirstByTestCodeOrderByTestVersionDesc(String testCode);

    Optional<CaregiverTest> findByTestCodeAndTestVersion(String testCode, int testVersion);

    Optional<CaregiverTest> findByTestCodeAndTestVersionAndActiveTrue(String testCode, int testVersion);
}
