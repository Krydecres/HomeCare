package vn.homecare.incident.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.incident.entity.WelfareCheck;
import vn.homecare.incident.entity.WelfareCheckStatus;

public interface WelfareCheckRepository extends JpaRepository<WelfareCheck, UUID> {

    List<WelfareCheck> findByCareRecipientId(UUID careRecipientId);

    List<WelfareCheck> findByStatus(WelfareCheckStatus status);
}
