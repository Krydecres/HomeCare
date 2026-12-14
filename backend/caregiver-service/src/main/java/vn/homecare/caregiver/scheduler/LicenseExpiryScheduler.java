package vn.homecare.caregiver.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.caregiver.service.LicenseExpiryService;

@Component
public class LicenseExpiryScheduler {
    private final LicenseExpiryService licenseExpiryService;

    public LicenseExpiryScheduler(LicenseExpiryService licenseExpiryService) {
        this.licenseExpiryService = licenseExpiryService;
    }

    @Scheduled(cron = "${homecare.caregiver.license-expiry-cron:0 0 2 * * *}", zone = "Asia/Ho_Chi_Minh")
    public void processDailyExpiryReminders() {
        licenseExpiryService.processDailyExpiryReminders();
        licenseExpiryService.purgeExpiredSensitiveFiles();
    }
}
