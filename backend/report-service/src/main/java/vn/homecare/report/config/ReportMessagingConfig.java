package vn.homecare.report.config;

import java.util.List;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.homecare.common.event.EventSubscriptions;

/**
 * Queues of report-service on {@code homecare.events} (09_Service_Catalog SV15 "Event nhận: tất cả"): one queue per
 * routing key {@code report-service.<key>} with its DLQ (NM-0062, US-11-007).
 */
@Configuration
public class ReportMessagingConfig {

    public static final String SERVICE = "report-service";
    public static final String AUDIT_QUEUE = SERVICE + ".audit.recorded";

    /** Business events that feed the dashboard / staffing / performance read models. */
    public static final List<String> PROJECTED_EVENTS = List.of(
            "account.registered",
            "booking.created",
            "booking.confirmed",
            "booking.cancelled",
            "shift.completed",
            "dispatch.no-match",
            "payment.succeeded",
            "payment.refunded",
            "incident.sos-raised",
            "incident.closed",
            "care.no-show-detected",
            "caregiver.verified",
            "caregiver.suspended",
            "review.submitted");

    @Bean
    public Declarables reportAuditQueue(TopicExchange homecareEventsExchange) {
        return EventSubscriptions.declare(SERVICE, List.of("audit.recorded"), homecareEventsExchange);
    }

    @Bean
    public Declarables reportProjectionQueues(TopicExchange homecareEventsExchange) {
        return EventSubscriptions.declare(SERVICE, PROJECTED_EVENTS, homecareEventsExchange);
    }

    /** Used in {@code @RabbitListener(queues = "#{@reportProjectionQueueNames}")}. */
    @Bean
    public String[] reportProjectionQueueNames() {
        return EventSubscriptions.queueNames(SERVICE, PROJECTED_EVENTS);
    }
}
