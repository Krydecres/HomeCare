package vn.homecare.carerecord.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.carerecord.service.VisitService;

/** No-show detection: emit care.no-show-detected for scheduled visits past threshold. */
@Component
public class NoShowScheduler {

    private final VisitService visitService;

    public NoShowScheduler(VisitService visitService) {
        this.visitService = visitService;
    }

    @Scheduled(cron = "0 0/15 * * * *")
    public void detectNoShow() {
        // Stub: full implementation requires shift time queries; deferred to follow-up.
    }
}
