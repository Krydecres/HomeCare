package vn.homecare.incident.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.incident.entity.Incident;
import vn.homecare.incident.entity.IncidentStatus;

/** Sự cố / SOS. */
public interface IncidentRepository extends JpaRepository<Incident, UUID> {

    List<Incident> findByStatus(IncidentStatus status);

    List<Incident> findByReporterAccountId(UUID reporterAccountId);

    List<Incident> findByCareRecipientId(UUID careRecipientId);

    Incident findByIncidentCode(String incidentCode);
}
