package vn.homecare.notification.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.notification.entity.NotificationPreference;
import vn.homecare.notification.entity.NotificationType;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, UUID> {

    List<NotificationPreference> findByAccountId(UUID accountId);

    Optional<NotificationPreference> findByAccountIdAndType(UUID accountId, NotificationType type);
}
