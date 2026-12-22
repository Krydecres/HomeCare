package vn.homecare.carerecord.config;

import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.homecare.carerecord.entity.AlertLevel;
import vn.homecare.carerecord.entity.CarePlan;
import vn.homecare.carerecord.entity.CarePlanId;
import vn.homecare.carerecord.entity.CarePlanStatus;
import vn.homecare.carerecord.entity.CareTask;
import vn.homecare.carerecord.entity.TaskLog;
import vn.homecare.carerecord.entity.TaskResult;
import vn.homecare.carerecord.entity.Visit;
import vn.homecare.carerecord.entity.VisitStatus;
import vn.homecare.carerecord.entity.VitalSigns;
import vn.homecare.carerecord.entity.VitalType;
import vn.homecare.carerecord.repository.CarePlanRepository;
import vn.homecare.carerecord.repository.CareTaskRepository;
import vn.homecare.carerecord.repository.TaskLogRepository;
import vn.homecare.carerecord.repository.VisitRepository;
import vn.homecare.carerecord.repository.VitalSignsRepository;

/**
 * Seed demo data for care-record-service aligned with identity, customer, and booking demo UUIDs (US-15-009, profile
 * {@code demo} only; fake data).
 */
@Component
@Profile("demo")
public class DemoDataConfig implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataConfig.class);

    public static final UUID CARE_RECIPIENT_ID = UUID.fromString("22220000-0000-7000-8000-000000000001");
    public static final UUID CAREGIVER_ID = UUID.fromString("44440000-0000-7000-8000-000000000001");
    public static final UUID SHIFT_ID = UUID.fromString("77770000-0000-7000-8000-000000000004");
    public static final UUID VISIT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    public static final UUID CARE_TASK_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    public static final UUID VITAL_SIGN_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    public static final UUID TASK_LOG_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");

    private final CarePlanRepository carePlanRepository;
    private final CareTaskRepository careTaskRepository;
    private final VisitRepository visitRepository;
    private final VitalSignsRepository vitalSignsRepository;
    private final TaskLogRepository taskLogRepository;

    public DemoDataConfig(
            CarePlanRepository carePlanRepository,
            CareTaskRepository careTaskRepository,
            VisitRepository visitRepository,
            VitalSignsRepository vitalSignsRepository,
            TaskLogRepository taskLogRepository) {
        this.carePlanRepository = carePlanRepository;
        this.careTaskRepository = careTaskRepository;
        this.visitRepository = visitRepository;
        this.vitalSignsRepository = vitalSignsRepository;
        this.taskLogRepository = taskLogRepository;
    }

    @Override
    public void run(String... args) {
        if (visitRepository.findByShiftId(SHIFT_ID).isPresent()) {
            log.info("Demo data already seeded, skipping.");
            return;
        }
        log.info("Seeding demo data for care-record-service (SH-DEMO04)...");

        Instant now = Instant.now();

        if (carePlanRepository.findById(new CarePlanId(CARE_RECIPIENT_ID, 1)).isEmpty()) {
            CarePlan carePlan = new CarePlan(CARE_RECIPIENT_ID, 1, CarePlanStatus.ACTIVE, now);
            carePlanRepository.save(carePlan);
        }

        if (careTaskRepository.findById(CARE_TASK_ID).isEmpty()) {
            CareTask careTask = new CareTask(
                    CARE_TASK_ID,
                    CARE_RECIPIENT_ID,
                    1,
                    "Kiểm tra huyết áp",
                    LocalTime.of(9, 0),
                    true,
                    "Đo huyết áp buổi sáng",
                    false);
            careTaskRepository.save(careTask);
        }

        Visit visit = new Visit(VISIT_ID, SHIFT_ID, CAREGIVER_ID, 1, VisitStatus.CHECKED_IN);
        visit.setEnRouteAt(now.minusSeconds(1800));
        visit.setCheckinAt(now.minusSeconds(900));
        visitRepository.save(visit);

        if (taskLogRepository.findById(TASK_LOG_ID).isEmpty()) {
            TaskLog taskLog = new TaskLog(
                    TASK_LOG_ID,
                    visit,
                    CARE_TASK_ID,
                    TaskResult.DONE,
                    now.minusSeconds(300),
                    null,
                    "Hoàn thành đo huyết áp (dữ liệu mẫu demo)");
            taskLogRepository.save(taskLog);
        }

        if (vitalSignsRepository.findById(VITAL_SIGN_ID).isEmpty()) {
            VitalSigns vital = new VitalSigns(
                    VITAL_SIGN_ID,
                    visit,
                    CARE_RECIPIENT_ID,
                    VitalType.BP_SYS,
                    "125",
                    "mmHg",
                    now.minusSeconds(120),
                    AlertLevel.NORMAL);
            vitalSignsRepository.save(vital);
        }

        log.info("Demo data seeded successfully for care-record-service.");
    }
}
