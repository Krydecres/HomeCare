package vn.homecare.dispatch.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.dispatch.entity.BusySlot;

public interface BusySlotRepository extends JpaRepository<BusySlot, UUID> {
    @Modifying
    @Query(
            value =
                    "INSERT INTO dispatch.caregiver_match_locks(caregiver_id) VALUES (:caregiverId) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    int createCaregiverLockIfMissing(@Param("caregiverId") UUID caregiverId);

    @Query(
            value =
                    "SELECT caregiver_id FROM dispatch.caregiver_match_locks WHERE caregiver_id = :caregiverId FOR UPDATE",
            nativeQuery = true)
    UUID lockCaregiver(@Param("caregiverId") UUID caregiverId);

    boolean existsByCaregiverIdAndEndAtAfterAndStartAtBefore(UUID caregiverId, Instant startAt, Instant endAt);

    List<BusySlot> findByCaregiverIdAndStartAtBetween(UUID caregiverId, Instant from, Instant to);

    List<BusySlot> findByCaregiverId(UUID caregiverId);

    java.util.Optional<BusySlot> findByCaregiverIdAndShiftId(UUID caregiverId, UUID shiftId);

    void deleteByShiftId(UUID shiftId);
}
