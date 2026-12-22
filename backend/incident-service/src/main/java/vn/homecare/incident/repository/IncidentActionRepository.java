package vn.homecare.incident.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.incident.entity.IncidentAction;

public interface IncidentActionRepository extends JpaRepository<IncidentAction, UUID> {

    List<IncidentAction> findByIncidentIdOrderByCreatedAtAsc(UUID incidentId);
}
