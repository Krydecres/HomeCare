package vn.homecare.notification.config;

import java.util.List;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.homecare.common.event.EventSubscriptions;

/**
 * Queues of notification-service (09_Service_Catalog SV12 "Event nhận: hầu hết event"): one queue per routing key
 * {@code notification-service.<key>} with DLQ (NM-0062, US-11-007).
 */
@Configuration
public class NotificationMessagingConfig {

    public static final String SERVICE = "notification-service";

    public static final List<String> EVENTS = List.of(
            "account.registered",
            "account.caregiver-registered",
            "account.roles-changed",
            "account.new-login",
            "account.password-reset",
            "account.locked",
            "account.deleted",
            "care-recipient.created",
            "booking.created",
            "booking.cancelled",
            "booking.no-match",
            "dispatch.assigned",
            "dispatch.recurring-backup-proposed",
            "dispatch.recurring-primary-left",
            "shift.caregiver-cancelled",
            "shift.replacement-started",
            "booking.replacement-unfilled",
            "catalog.compensation-voucher-issued",
            "dispatch.manual-escalated",
            "offer.sent",
            "shift.started",
            "shift.completed",
            "care.checked-in",
            "care.checked-out",
            "care.report-ready",
            "care.vital-alert",
            "care.no-show-detected",
            "payment.succeeded",
            "payment.failed",
            "payment.refunded",
            "incident.sos-raised",
            "caregiver.verified",
            "caregiver.verification-updated",
            "caregiver.license-expiring",
            "caregiver.suspended");

    @Bean
    public Declarables notificationQueues(TopicExchange homecareEventsExchange) {
        return EventSubscriptions.declare(SERVICE, EVENTS, homecareEventsExchange);
    }

    @Bean
    public String[] notificationQueueNames() {
        return EventSubscriptions.queueNames(SERVICE, EVENTS);
    }
}
