package vn.homecare.caregiver.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.CaregiverCancellation;

public interface CaregiverCancellationRepository extends JpaRepository<CaregiverCancellation, UUID> {
    Optional<CaregiverCancellation> findByShiftId(UUID shiftId);

    List<CaregiverCancellation> findByCaregiverIdAndLateTrueAndWaivedAtIsNullAndCancelledAtAfter(
            UUID caregiverId, Instant since);

    List<CaregiverCancellation> findByLateTrueAndWaivedAtIsNullAndEvidenceKeyIsNotNull();
}
