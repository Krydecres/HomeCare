package vn.homecare.notification.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.notification.entity.Broadcast;
import vn.homecare.notification.entity.BroadcastStatus;

public interface BroadcastRepository extends JpaRepository<Broadcast, UUID> {

    long countByCreatedAtAfter(Instant after);

    List<Broadcast> findByStatusAndScheduledAtLessThanEqual(BroadcastStatus status, Instant now);

    Page<Broadcast> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
