package vn.homecare.caregiver.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.caregiver.service.VerificationService;

@Component
public class CaregiverSuspensionScheduler {
    private final VerificationService verificationService;

    public CaregiverSuspensionScheduler(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @Scheduled(cron = "${homecare.caregiver.suspension-review-cron:0 0 * * * *}", zone = "Asia/Ho_Chi_Minh")
    public void reviewExpiredSuspensions() {
        verificationService.reviewExpiredSuspensions();
    }
}
