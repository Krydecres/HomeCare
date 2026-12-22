package vn.homecare.carerecord.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.LocationPing;

public interface LocationPingRepository extends JpaRepository<LocationPing, UUID> {

    List<LocationPing> findByShiftIdOrderByRecordedAtDesc(UUID shiftId);
}
