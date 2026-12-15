package vn.homecare.customer.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.homecare.customer.entity.ShiftAccessGrant;

public interface ShiftAccessGrantRepository extends JpaRepository<ShiftAccessGrant, UUID> {
    Optional<ShiftAccessGrant> findByShiftId(UUID shiftId);

    List<ShiftAccessGrant> findByCareRecipientIdAndRevokedFalseOrderByStartTimeAsc(UUID careRecipientId);

    @Query("""
            select count(g) > 0 from ShiftAccessGrant g
            where g.careRecipientId = :careRecipientId
              and g.caregiverAccountId = :caregiverAccountId
              and g.revoked = false
              and :now between :windowStartCutoff and g.endTime
            """)
    boolean hasGrant(UUID careRecipientId, UUID caregiverAccountId, Instant now, Instant windowStartCutoff);

    List<ShiftAccessGrant> findByCareRecipientIdAndCaregiverAccountIdAndRevokedFalse(
            UUID careRecipientId, UUID caregiverAccountId);
}
