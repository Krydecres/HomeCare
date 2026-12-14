package vn.homecare.notification.repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import vn.homecare.notification.entity.DeliveryAttempt;

public interface DeliveryAttemptRepository extends JpaRepository<DeliveryAttempt, UUID> {

    /** Due attempts, locked with SKIP LOCKED so several instances never send the same one twice. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("""
            SELECT a FROM DeliveryAttempt a
            WHERE a.status = vn.homecare.notification.entity.DeliveryStatus.QUEUED AND a.nextAttemptAt <= :now
            ORDER BY a.nextAttemptAt
            """)
    List<DeliveryAttempt> findDue(@Param("now") Instant now, Limit limit);

    List<DeliveryAttempt> findByNotificationId(UUID notificationId);
}
