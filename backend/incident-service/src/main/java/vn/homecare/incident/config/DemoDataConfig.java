package vn.homecare.incident.config;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.homecare.incident.entity.Incident;
import vn.homecare.incident.entity.IncidentAction;
import vn.homecare.incident.entity.IncidentPriority;
import vn.homecare.incident.entity.IncidentStatus;
import vn.homecare.incident.entity.IncidentType;
import vn.homecare.incident.repository.IncidentActionRepository;
import vn.homecare.incident.repository.IncidentRepository;

/**
 * Seed demo data for incident-service aligned with identity, customer, and booking demo UUIDs in Quy Nhon Nam / Gia
 * Lai (US-15-009, profile {@code demo} only; fake data).
 */
@Component
@Profile("demo")
public class DemoDataConfig implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataConfig.class);

    public static final UUID INCIDENT_ID = UUID.fromString("88888888-8888-8888-8888-888888888888");
    public static final UUID INCIDENT_2_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    public static final UUID INCIDENT_ACTION_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");
    public static final UUID DEMO_CUSTOMER_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000001");
    public static final UUID DEMO_CAREGIVER_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000004");
    public static final UUID DEMO_DISPATCHER_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000005");
    public static final UUID SHIFT_IN_PROGRESS_ID = UUID.fromString("77770000-0000-7000-8000-000000000004");
    public static final UUID SHIFT_HOSPITAL_ID = UUID.fromString("77770000-0000-7000-8000-000000000003");
    public static final UUID CARE_RECIPIENT_ELDERLY_ID = UUID.fromString("22220000-0000-7000-8000-000000000001");
    public static final UUID CARE_RECIPIENT_HOSPITAL_ID = UUID.fromString("22220000-0000-7000-8000-000000000002");

    private final IncidentRepository incidentRepository;
    private final IncidentActionRepository incidentActionRepository;

    public DemoDataConfig(IncidentRepository incidentRepository, IncidentActionRepository incidentActionRepository) {
        this.incidentRepository = incidentRepository;
        this.incidentActionRepository = incidentActionRepository;
    }

    @Override
    public void run(String... args) {
        log.info("Checking demo data for incident-service...");

        if (incidentRepository.findById(INCIDENT_ID).isEmpty()) {
            // Incident P1 SOS raised by demo.caregiver during active shift SH-DEMO04 (Quy Nhon Nam, Gia Lai)
            Incident incident = new Incident(
                    INCIDENT_ID,
                    "INC-000001",
                    IncidentType.SOS,
                    IncidentPriority.P1,
                    IncidentStatus.OPEN,
                    DEMO_CAREGIVER_ACCOUNT_ID);
            incident.setShiftId(SHIFT_IN_PROGRESS_ID);
            incident.setCareRecipientId(CARE_RECIPIENT_ELDERLY_ID);
            incident.setLocation("{\"type\":\"Point\",\"coordinates\":[109.2190,13.7580]}");
            incidentRepository.save(incident);

            if (incidentActionRepository.findById(INCIDENT_ACTION_ID).isEmpty()) {
                IncidentAction action = new IncidentAction(
                        INCIDENT_ACTION_ID,
                        incident,
                        DEMO_DISPATCHER_ACCOUNT_ID,
                        "DISPATCH",
                        "Đã tiếp nhận SOS khẩn cấp tại Phường Quy Nhơn Nam (dữ liệu mẫu demo)");
                incidentActionRepository.save(action);
            }
        }

        if (incidentRepository.findById(INCIDENT_2_ID).isEmpty()) {
            // Second incident P2 MEDICAL raised by demo.customer for hospital shift SH-DEMO03 (BV Da khoa Gia Lai QN)
            Incident incident2 = new Incident(
                    INCIDENT_2_ID,
                    "INC-000002",
                    IncidentType.MEDICAL,
                    IncidentPriority.P2,
                    IncidentStatus.IN_PROGRESS,
                    DEMO_CUSTOMER_ACCOUNT_ID);
            incident2.setShiftId(SHIFT_HOSPITAL_ID);
            incident2.setCareRecipientId(CARE_RECIPIENT_HOSPITAL_ID);
            incident2.setLocation("{\"type\":\"Point\",\"coordinates\":[109.2286,13.7695]}");
            incident2.setAtHospital(true);
            incidentRepository.save(incident2);
        }

        log.info("Demo data seeded successfully for incident-service.");
    }
}
