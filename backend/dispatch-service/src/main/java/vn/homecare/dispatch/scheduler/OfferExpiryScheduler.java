package vn.homecare.dispatch.scheduler;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.entity.OfferStatus;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.ShiftOfferRepository;
import vn.homecare.dispatch.service.MatchingService;
import vn.homecare.dispatch.service.WorkLimitService;
@Component
public class OfferExpiryScheduler {
    private final ShiftOfferRepository offerRepository;
    private final DispatchRequestRepository dispatchRepository;
    private final MatchingService matchingService;
    private final WorkLimitService workLimitService;
    public OfferExpiryScheduler(ShiftOfferRepository offerRepository, DispatchRequestRepository dispatchRepository,
            MatchingService matchingService, WorkLimitService workLimitService) {
        this.offerRepository = offerRepository; this.dispatchRepository = dispatchRepository;
        this.matchingService = matchingService; this.workLimitService = workLimitService;
    }
    @Scheduled(fixedDelayString = "${homecare.dispatch.offer-expiry-interval:60000}")
    @Transactional
    public void expireOffersAndRetrySearching() {
        Instant now = Instant.now();
        for (var offer : offerRepository.findByStatusAndExpiresAtBefore(OfferStatus.SENT, now)) {
            offer.setStatus(OfferStatus.EXPIRED); offer.setRespondedAt(now); offerRepository.save(offer);
            dispatchRepository.findById(offer.getDispatchRequestId()).ifPresent(request -> {
                boolean open = offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId()).stream()
                        .anyMatch(item -> item.getStatus() == OfferStatus.SENT);
                if (!open && request.getStatus() != DispatchStatus.ASSIGNED) {
                    workLimitService.release(request.getShiftId());
                    request.setStatus(DispatchStatus.SEARCHING); request.setNextSearchAt(now); dispatchRepository.save(request);
                }
            });
        }
        dispatchRepository.findByStatusAndNextSearchAtLessThanEqualOrderByStartAtAsc(DispatchStatus.SEARCHING, now)
                .forEach(request -> matchingService.retry(request.getId()));
    }
}
