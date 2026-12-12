package vn.homecare.notification.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.notification.entity.EmergencyLink;

public interface EmergencyLinkRepository extends JpaRepository<EmergencyLink, UUID> {

    Optional<EmergencyLink> findByTokenHash(String tokenHash);
}
