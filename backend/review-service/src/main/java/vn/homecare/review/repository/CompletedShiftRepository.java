package vn.homecare.review.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.review.entity.CompletedShift;

public interface CompletedShiftRepository extends JpaRepository<CompletedShift, UUID> {
    Optional<CompletedShift> findByShiftId(UUID shiftId);
}
