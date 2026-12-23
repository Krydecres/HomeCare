package vn.homecare.caregiver.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.caregiver.entity.UrgentAvailability;

public interface UrgentAvailabilityRepository extends JpaRepository<UrgentAvailability, UUID> {
    Optional<UrgentAvailability> findByCaregiverId(UUID caregiverId);

    @Modifying
    @Query("UPDATE UrgentAvailability u SET u.latitude = null, u.longitude = null, u.lastSeenAt = null "
            + "WHERE u.updatedAt < :cutoff AND (u.latitude IS NOT NULL OR u.longitude IS NOT NULL)")
    int purgeStaleLocations(@Param("cutoff") Instant cutoff);
}
