package vn.homecare.notification.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.notification.entity.Notification;
import vn.homecare.notification.entity.NotificationType;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findByAccountId(UUID accountId, Pageable pageable);

    Page<Notification> findByAccountIdAndReadAtIsNull(UUID accountId, Pageable pageable);

    long countByAccountIdAndReadAtIsNull(UUID accountId);

    Optional<Notification> findByIdAndAccountId(UUID id, UUID accountId);

    boolean existsBySourceEventIdAndAccountIdAndType(UUID sourceEventId, UUID accountId, NotificationType type);

    long countByAccountIdAndTypeAndCreatedAtAfter(UUID accountId, NotificationType type, Instant after);

    @Modifying
    @Query("UPDATE Notification n SET n.readAt = :at WHERE n.accountId = :accountId AND n.readAt IS NULL")
    int markAllRead(@Param("accountId") UUID accountId, @Param("at") Instant at);
}
