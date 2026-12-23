package vn.homecare.dispatch.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.dispatch.service.MatchingService;

@Component
public class OfferExpiryScheduler {
    private final MatchingService matchingService;

    public OfferExpiryScheduler(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @Scheduled(fixedDelayString = "${homecare.dispatch.offer-expiry-interval:60000}")
    public void expireOffersAndRetrySearching() {
        matchingService.expireOffersAndRetrySearching();
    }
}
