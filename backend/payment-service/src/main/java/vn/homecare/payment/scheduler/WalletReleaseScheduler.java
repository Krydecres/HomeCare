package vn.homecare.payment.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.payment.service.EarningService;
import vn.homecare.payment.service.RefundService;

/**
 * Releases eligible pending caregiver/partner earnings after the 24h complaint window (OQ-029)
 * and retries failed automatic gateway refunds (US-10-002).
 */
@Component
public class WalletReleaseScheduler {

    private final EarningService earningService;
    private final RefundService refundService;

    public WalletReleaseScheduler(EarningService earningService, RefundService refundService) {
        this.earningService = earningService;
        this.refundService = refundService;
    }

    @Scheduled(fixedDelayString = "${homecare.payment.release-poll-delay:PT5M}")
    public void runEscrowReleaseAndRefundRetry() {
        earningService.releaseEligibleEarnings();
        refundService.retryFailedRefunds();
    }
}
