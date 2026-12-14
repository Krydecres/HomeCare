package vn.homecare.notification.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.notification.entity.VapidKeyPair;

public interface VapidKeyPairRepository extends JpaRepository<VapidKeyPair, UUID> {

    Optional<VapidKeyPair> findFirstByOrderByCreatedAtAsc();
}
