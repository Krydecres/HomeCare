package vn.homecare.booking.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.homecare.booking.service.BookingService;

/**
 * Periodic cleanup of unpaid PENDING_PAYMENT bookings (>15m) and 24h/2h shift reminders (US-05-012).
 */
@Component
public class BookingExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(BookingExpiryScheduler.class);

    private final BookingService bookingService;

    public BookingExpiryScheduler(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "${homecare.booking.expiry-poll-delay:PT1M}")
    public void expirePendingPayments() {
        int count = bookingService.expirePendingPayments();
        if (count > 0) {
            log.info("Cancelled {} expired PENDING_PAYMENT bookings", count);
        }
    }

    @Scheduled(fixedDelayString = "${homecare.booking.reminder-poll-delay:PT5M}")
    public void sendShiftReminders() {
        int count = bookingService.sendUpcomingShiftReminders();
        if (count > 0) {
            log.info("Queued {} upcoming shift reminder events", count);
        }
    }
}
