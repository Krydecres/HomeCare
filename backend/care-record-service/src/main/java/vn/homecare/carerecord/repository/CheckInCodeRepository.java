package vn.homecare.carerecord.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.CheckInCode;

public interface CheckInCodeRepository extends JpaRepository<CheckInCode, UUID> {

    Optional<CheckInCode> findByShiftId(UUID shiftId);
}
