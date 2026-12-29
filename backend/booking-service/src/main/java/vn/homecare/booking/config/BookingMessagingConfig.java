package vn.homecare.booking.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ queues and DLQs for booking-service on {@code homecare.events} (09_Service_Catalog SV08, OQ-044).
 */
@Configuration
public class BookingMessagingConfig {

    public static final String QUEUE_PAYMENT_SUCCEEDED = "booking-service.payment.succeeded";
    public static final String QUEUE_PAYMENT_FAILED = "booking-service.payment.failed";
    public static final String QUEUE_DISPATCH_ASSIGNED = "booking-service.dispatch.assigned";
    public static final String QUEUE_RECURRING_BACKUP_PROPOSED = "booking-service.dispatch.recurring-backup-proposed";
    public static final String QUEUE_DISPATCH_NO_MATCH = "booking-service.dispatch.no-match";
    public static final String QUEUE_DISPATCH_REPLACEMENT_NEEDED = "booking-service.dispatch.replacement-needed";
    public static final String QUEUE_CARE_CHECKED_IN = "booking-service.care.checked-in";
    public static final String QUEUE_CARE_CHECKED_OUT = "booking-service.care.checked-out";
    public static final String QUEUE_ACCOUNT_DELETION_REQUESTED = "booking-service.account.deletion-requested";

    @Bean
    public Declarables bookingQueuesAndBindings(TopicExchange homecareEventsExchange) {
        List<Declarable> declarables = new ArrayList<>();
        addQueueWithDlq(declarables, homecareEventsExchange, QUEUE_PAYMENT_SUCCEEDED, "payment.succeeded");
        addQueueWithDlq(declarables, homecareEventsExchange, QUEUE_PAYMENT_FAILED, "payment.failed");
        addQueueWithDlq(declarables, homecareEventsExchange, QUEUE_DISPATCH_ASSIGNED, "dispatch.assigned");
        addQueueWithDlq(
                declarables,
                homecareEventsExchange,
                QUEUE_RECURRING_BACKUP_PROPOSED,
                "dispatch.recurring-backup-proposed");
        addQueueWithDlq(declarables, homecareEventsExchange, QUEUE_DISPATCH_NO_MATCH, "dispatch.no-match");
        addQueueWithDlq(
                declarables, homecareEventsExchange, QUEUE_DISPATCH_REPLACEMENT_NEEDED, "dispatch.replacement-needed");
        addQueueWithDlq(declarables, homecareEventsExchange, QUEUE_CARE_CHECKED_IN, "care.checked-in");
        addQueueWithDlq(declarables, homecareEventsExchange, QUEUE_CARE_CHECKED_OUT, "care.checked-out");
        addQueueWithDlq(
                declarables, homecareEventsExchange, QUEUE_ACCOUNT_DELETION_REQUESTED, "account.deletion-requested");
        return new Declarables(declarables);
    }

    private static void addQueueWithDlq(
            List<Declarable> declarables, TopicExchange exchange, String queueName, String routingKey) {
        String dlqName = queueName + ".dlq";
        Queue dlq = QueueBuilder.durable(dlqName).build();
        Queue queue = QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", dlqName)
                .build();
        Binding binding = BindingBuilder.bind(queue).to(exchange).with(routingKey);
        declarables.add(dlq);
        declarables.add(queue);
        declarables.add(binding);
    }
}
