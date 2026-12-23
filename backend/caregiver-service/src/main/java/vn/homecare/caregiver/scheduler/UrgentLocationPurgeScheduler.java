package vn.homecare.caregiver.scheduler;

import java.time.Duration;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.caregiver.service.AvailabilityService;

@Component
public class UrgentLocationPurgeScheduler {
    private static final Duration RETENTION = Duration.ofHours(24);
    private final AvailabilityService availabilityService;

    public UrgentLocationPurgeScheduler(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @Scheduled(cron = "${homecare.caregiver.urgent-location-purge-cron:0 0 * * * *}", zone = "Asia/Ho_Chi_Minh")
    public void purgeExpiredLocations() {
        availabilityService.purgeExpiredUrgentLocations(Instant.now().minus(RETENTION));
    }
}
