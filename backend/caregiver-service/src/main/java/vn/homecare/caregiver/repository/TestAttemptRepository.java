package vn.homecare.caregiver.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.TestAttempt;

public interface TestAttemptRepository extends JpaRepository<TestAttempt, UUID> {
    List<TestAttempt> findByCaregiverIdAndTestCodeOrderByTakenAtDesc(UUID caregiverId, String testCode);

    List<TestAttempt> findByCaregiverId(UUID caregiverId);

    long countByCaregiverIdAndTestCodeAndPassedFalseAndTakenAtAfter(UUID caregiverId, String testCode, Instant after);

    long countByCaregiverIdAndTestCode(UUID caregiverId, String testCode);

    java.util.Optional<TestAttempt> findFirstByCaregiverIdAndTestCodeOrderByTakenAtDesc(
            UUID caregiverId, String testCode);
}
