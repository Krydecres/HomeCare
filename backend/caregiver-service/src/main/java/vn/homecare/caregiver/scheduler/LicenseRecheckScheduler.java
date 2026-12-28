package vn.homecare.caregiver.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.caregiver.service.LicenseRecheckService;

@Component
public class LicenseRecheckScheduler {
    private final LicenseRecheckService service;

    public LicenseRecheckScheduler(LicenseRecheckService service) {
        this.service = service;
    }

    @Scheduled(cron = "${homecare.caregiver.license-recheck-cron:0 30 3 * * *}", zone = "Asia/Ho_Chi_Minh")
    public void processQuarterlySample() {
        service.scheduleQuarterlySample();
    }
}
