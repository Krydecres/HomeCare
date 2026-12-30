package vn.homecare.carerecord.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.carerecord.service.VisitService;

/** No-show detection: quét Visit SCHEDULED quá giờ chưa check-in, chuyển NO_SHOW và phát care.no-show-detected. */
@Component
public class NoShowScheduler {

    private final VisitService visitService;

    public NoShowScheduler(VisitService visitService) {
        this.visitService = visitService;
    }

    @Scheduled(cron = "0 0/15 * * * *")
    public void detectNoShow() {
        visitService.detectAndMarkNoShows();
    }
}
