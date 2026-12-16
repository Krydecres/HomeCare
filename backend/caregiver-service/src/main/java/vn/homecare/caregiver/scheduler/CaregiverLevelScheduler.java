package vn.homecare.caregiver.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.caregiver.service.CaregiverLevelService;

@Component
public class CaregiverLevelScheduler {
    private final CaregiverLevelService caregiverLevelService;

    public CaregiverLevelScheduler(CaregiverLevelService caregiverLevelService) {
        this.caregiverLevelService = caregiverLevelService;
    }

    @Scheduled(cron = "${homecare.caregiver.level-recalculation-cron:0 30 2 * * *}", zone = "Asia/Ho_Chi_Minh")
    public void recalculate() {
        caregiverLevelService.recalculateAll();
    }
}
