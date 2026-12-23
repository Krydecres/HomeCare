package vn.homecare.caregiver.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.CaregiverTestSession;

public interface CaregiverTestSessionRepository extends JpaRepository<CaregiverTestSession, UUID> {
    Optional<CaregiverTestSession> findByIdAndCaregiverId(UUID id, UUID caregiverId);
}
