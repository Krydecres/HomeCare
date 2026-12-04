package vn.homecare.catalog.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.catalog.entity.ServiceAreaWaitlist;

public interface ServiceAreaWaitlistRepository extends JpaRepository<ServiceAreaWaitlist, UUID> {
    Optional<ServiceAreaWaitlist> findByWardCodeAndAccountId(String wardCode, UUID accountId);

    long countByWardCode(String wardCode);
}
