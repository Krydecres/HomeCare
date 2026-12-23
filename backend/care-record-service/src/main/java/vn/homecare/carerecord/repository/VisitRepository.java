package vn.homecare.carerecord.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.Visit;
import vn.homecare.carerecord.entity.VisitStatus;

public interface VisitRepository extends JpaRepository<Visit, UUID> {

    Optional<Visit> findByShiftId(UUID shiftId);

    Optional<Visit> findByIdempotencyKey(String idempotencyKey);

    List<Visit> findByStatusAndCheckinAtIsNullAndScheduledStartBefore(VisitStatus status, Instant before);
}
