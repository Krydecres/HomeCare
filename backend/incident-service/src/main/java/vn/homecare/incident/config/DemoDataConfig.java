package vn.homecare.incident.config;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import vn.homecare.incident.entity.Incident;
import vn.homecare.incident.entity.IncidentAction;
import vn.homecare.incident.entity.IncidentPriority;
import vn.homecare.incident.entity.IncidentStatus;
import vn.homecare.incident.entity.IncidentType;
import vn.homecare.incident.repository.IncidentActionRepository;
import vn.homecare.incident.repository.IncidentRepository;

/** Seed demo data for C3 package (UI-52). */
@Component
public class DemoDataConfig implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataConfig.class);

    private static final UUID INCIDENT_ID = UUID.fromString("88888888-8888-8888-8888-888888888888");
    private static final UUID INCIDENT_ACTION_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");
    private static final UUID REPORTER_ACCOUNT_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID SHIFT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CARE_RECIPIENT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final IncidentRepository incidentRepository;
    private final IncidentActionRepository incidentActionRepository;

    public DemoDataConfig(IncidentRepository incidentRepository, IncidentActionRepository incidentActionRepository) {
        this.incidentRepository = incidentRepository;
        this.incidentActionRepository = incidentActionRepository;
    }

    @Override
    public void run(String... args) {
        if (incidentRepository.findById(INCIDENT_ID).isPresent()) {
            log.info("Demo data already seeded, skipping.");
            return;
        }
        log.info("Seeding demo data for C3 package...");

        // Incident P1 SOS
        Incident incident = new Incident(
                INCIDENT_ID,
                "INC-000001",
                IncidentType.SOS,
                IncidentPriority.P1,
                IncidentStatus.OPEN,
                REPORTER_ACCOUNT_ID);
        incident.setShiftId(SHIFT_ID);
        incident.setCareRecipientId(CARE_RECIPIENT_ID);
        incident.setLocation("{\"type\":\"Point\",\"coordinates\":[10.762622,106.660172]}");
        incidentRepository.save(incident);

        // Incident action
        IncidentAction action = new IncidentAction(
                INCIDENT_ACTION_ID, incident, REPORTER_ACCOUNT_ID, "DISPATCH", "Đã gửi SOS khẩn cấp, chờ dispatch");
        incidentActionRepository.save(action);

        // Second incident P2 MEDICAL
        UUID incident2Id = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        Incident incident2 = new Incident(
                incident2Id,
                "INC-000002",
                IncidentType.MEDICAL,
                IncidentPriority.P2,
                IncidentStatus.IN_PROGRESS,
                REPORTER_ACCOUNT_ID);
        incident2.setShiftId(SHIFT_ID);
        incident2.setCareRecipientId(CARE_RECIPIENT_ID);
        incident2.setLocation("{\"type\":\"Point\",\"coordinates\":[10.775,106.665]}");
        incident2.setAtHospital(true);
        incidentRepository.save(incident2);

        log.info("Demo data seeded successfully.");
    }
}
