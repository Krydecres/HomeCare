package vn.homecare.payment.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ queues and DLQ bindings for payment-service (09_Service_Catalog SV11, R-09, OQ-044).
 */
@Configuration
public class PaymentMessagingConfig {

    public static final String EXCHANGE = "homecare.events";
    public static final String QUEUE_BOOKING_CREATED = "payment.booking-created";
    public static final String QUEUE_BOOKING_CANCELLED = "payment.booking-cancelled";
    public static final String QUEUE_SHIFT_COMPLETED = "payment.shift-completed";
    public static final String QUEUE_DISPATCH_NO_MATCH = "payment.dispatch-no-match";
    public static final String QUEUE_REPLACEMENT_UNFILLED = "payment.booking-replacement-unfilled";
    public static final String QUEUE_CARE_NO_SHOW = "payment.care-no-show";
    public static final String QUEUE_DISPUTE_RAISED = "payment.dispute-raised";
    public static final String QUEUE_DISPUTE_RESOLVED = "payment.dispute-resolved";
    public static final String QUEUE_ACCOUNT_DELETION_REQUESTED = "payment.account-deletion-requested";
    public static final String QUEUE_CAREGIVER_SUSPENDED = "payment.caregiver-suspended";

    @Bean
    Queue paymentBookingCreatedQueue() {
        return durableWithDlq(QUEUE_BOOKING_CREATED);
    }

    @Bean
    Queue paymentBookingCancelledQueue() {
        return durableWithDlq(QUEUE_BOOKING_CANCELLED);
    }

    @Bean
    Queue paymentShiftCompletedQueue() {
        return durableWithDlq(QUEUE_SHIFT_COMPLETED);
    }

    @Bean
    Queue paymentDispatchNoMatchQueue() {
        return durableWithDlq(QUEUE_DISPATCH_NO_MATCH);
    }

    @Bean
    Queue paymentReplacementUnfilledQueue() {
        return durableWithDlq(QUEUE_REPLACEMENT_UNFILLED);
    }

    @Bean
    Queue paymentCareNoShowQueue() {
        return durableWithDlq(QUEUE_CARE_NO_SHOW);
    }

    @Bean
    Queue paymentDisputeRaisedQueue() {
        return durableWithDlq(QUEUE_DISPUTE_RAISED);
    }

    @Bean
    Queue paymentDisputeResolvedQueue() {
        return durableWithDlq(QUEUE_DISPUTE_RESOLVED);
    }

    @Bean
    Queue paymentAccountDeletionQueue() {
        return durableWithDlq(QUEUE_ACCOUNT_DELETION_REQUESTED);
    }

    @Bean
    Queue paymentCaregiverSuspendedQueue() {
        return durableWithDlq(QUEUE_CAREGIVER_SUSPENDED);
    }

    @Bean
    Binding bindBookingCreated(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentBookingCreatedQueue())
                .to(homecareEventsExchange)
                .with("booking.created");
    }

    @Bean
    Binding bindBookingCancelled(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentBookingCancelledQueue())
                .to(homecareEventsExchange)
                .with("booking.cancelled");
    }

    @Bean
    Binding bindShiftCompleted(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentShiftCompletedQueue())
                .to(homecareEventsExchange)
                .with("shift.completed");
    }

    @Bean
    Binding bindDispatchNoMatch(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentDispatchNoMatchQueue())
                .to(homecareEventsExchange)
                .with("dispatch.no-match");
    }

    @Bean
    Binding bindReplacementUnfilled(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentReplacementUnfilledQueue())
                .to(homecareEventsExchange)
                .with("booking.replacement-unfilled");
    }

    @Bean
    Binding bindCareNoShow(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentCareNoShowQueue())
                .to(homecareEventsExchange)
                .with("care.no-show-detected");
    }

    @Bean
    Binding bindDisputeRaised(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentDisputeRaisedQueue())
                .to(homecareEventsExchange)
                .with("dispute.raised");
    }

    @Bean
    Binding bindDisputeResolved(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentDisputeResolvedQueue())
                .to(homecareEventsExchange)
                .with("dispute.resolved");
    }

    @Bean
    Binding bindAccountDeletionRequested(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentAccountDeletionQueue())
                .to(homecareEventsExchange)
                .with("account.deletion-requested");
    }

    @Bean
    Binding bindCaregiverSuspended(TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(paymentCaregiverSuspendedQueue())
                .to(homecareEventsExchange)
                .with("caregiver.suspended");
    }

    private static Queue durableWithDlq(String queueName) {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(EXCHANGE + ".dlx")
                .deadLetterRoutingKey(queueName + ".dlq")
                .build();
    }
}
