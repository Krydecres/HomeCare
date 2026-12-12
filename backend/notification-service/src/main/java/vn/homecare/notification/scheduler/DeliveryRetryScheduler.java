package vn.homecare.notification.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.notification.service.BroadcastService;
import vn.homecare.notification.service.DeliveryService;
import vn.homecare.notification.service.WsTicketService;

/**
 * Background jobs of notification-service: retries of queued deliveries (US-11-007), scheduled broadcasts (US-13-007)
 * and cleanup of used ws-tickets (OQ-042).
 */
@Component
public class DeliveryRetryScheduler {

    private final DeliveryService deliveryService;
    private final BroadcastService broadcastService;
    private final WsTicketService wsTicketService;

    public DeliveryRetryScheduler(
            DeliveryService deliveryService, BroadcastService broadcastService, WsTicketService wsTicketService) {
        this.deliveryService = deliveryService;
        this.broadcastService = broadcastService;
        this.wsTicketService = wsTicketService;
    }

    @Scheduled(fixedDelayString = "${homecare.notification.jobs.retry-delay:PT15S}")
    public void deliverQueued() {
        deliveryService.deliverDue();
    }

    @Scheduled(fixedDelayString = "${homecare.notification.jobs.broadcast-delay:PT30S}")
    public void sendScheduledBroadcasts() {
        broadcastService.sendDue();
    }

    @Scheduled(fixedDelayString = "PT10M")
    public void purgeUsedTickets() {
        wsTicketService.purgeExpired();
    }
}
