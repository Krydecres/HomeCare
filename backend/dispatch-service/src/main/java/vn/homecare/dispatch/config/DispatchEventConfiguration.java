package vn.homecare.dispatch.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DispatchEventConfiguration {
    @Bean
    Queue dispatchAssignedRecurringQueue() {
        return QueueBuilder.durable("dispatch.dispatch.assigned")
                .deadLetterExchange("")
                .deadLetterRoutingKey("dispatch.dispatch.assigned.dlq")
                .build();
    }

    @Bean
    Queue dispatchAssignedRecurringDlq() {
        return QueueBuilder.durable("dispatch.dispatch.assigned.dlq").build();
    }

    @Bean
    Binding dispatchAssignedRecurringBinding(
            @Qualifier("dispatchAssignedRecurringQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("dispatch.assigned");
    }

    @Bean
    Queue dispatchNoMatchRecurringQueue() {
        return QueueBuilder.durable("dispatch.dispatch.no-match")
                .deadLetterExchange("")
                .deadLetterRoutingKey("dispatch.dispatch.no-match.dlq")
                .build();
    }

    @Bean
    Queue dispatchNoMatchRecurringDlq() {
        return QueueBuilder.durable("dispatch.dispatch.no-match.dlq").build();
    }

    @Bean
    Binding dispatchNoMatchRecurringBinding(
            @Qualifier("dispatchNoMatchRecurringQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("dispatch.no-match");
    }

    @Bean
    Queue dispatchBookingConfirmedQueue() {
        return QueueBuilder.durable("dispatch.booking.confirmed").build();
    }

    @Bean
    Binding dispatchBookingConfirmedBinding(
            @Qualifier("dispatchBookingConfirmedQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("booking.confirmed");
    }

    @Bean
    Queue dispatchCaregiverSuspendedQueue() {
        return QueueBuilder.durable("dispatch.caregiver.suspended").build();
    }

    @Bean
    Queue dispatchCaregiverLicenseExpiringQueue() {
        return QueueBuilder.durable("dispatch.caregiver.license-expiring").build();
    }

    @Bean
    Queue dispatchCaregiverMedicalLicenseExpiredQueue() {
        return QueueBuilder.durable("dispatch.caregiver.medical-license-expired")
                .build();
    }

    @Bean
    Binding dispatchCaregiverLicenseExpiringBinding(
            @Qualifier("dispatchCaregiverLicenseExpiringQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("caregiver.license-expiring");
    }

    @Bean
    Binding dispatchCaregiverMedicalLicenseExpiredBinding(
            @Qualifier("dispatchCaregiverMedicalLicenseExpiredQueue") Queue queue,
            TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("caregiver.medical-license-expired");
    }

    @Bean
    Queue dispatchBookingCancelledQueue() {
        return QueueBuilder.durable("dispatch.booking.cancelled").build();
    }

    @Bean
    Queue dispatchCareNoShowQueue() {
        return QueueBuilder.durable("dispatch.care.no-show-detected").build();
    }

    @Bean
    Queue dispatchShiftCaregiverCancelledQueue() {
        return QueueBuilder.durable("dispatch.shift.caregiver-cancelled").build();
    }

    @Bean
    Queue dispatchCaregiverAvailabilityQueue() {
        return QueueBuilder.durable("dispatch.caregiver.availability-changed").build();
    }

    @Bean
    Binding dispatchCaregiverSuspendedBinding(
            @Qualifier("dispatchCaregiverSuspendedQueue") Queue dispatchCaregiverSuspendedQueue,
            TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(dispatchCaregiverSuspendedQueue)
                .to(homecareEventsExchange)
                .with("caregiver.suspended");
    }

    @Bean
    Binding dispatchBookingCancelledBinding(
            @Qualifier("dispatchBookingCancelledQueue") Queue dispatchBookingCancelledQueue,
            TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(dispatchBookingCancelledQueue)
                .to(homecareEventsExchange)
                .with("booking.cancelled");
    }

    @Bean
    Binding dispatchCareNoShowBinding(
            @Qualifier("dispatchCareNoShowQueue") Queue dispatchCareNoShowQueue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(dispatchCareNoShowQueue)
                .to(homecareEventsExchange)
                .with("care.no-show-detected");
    }

    @Bean
    Binding dispatchShiftCaregiverCancelledBinding(
            @Qualifier("dispatchShiftCaregiverCancelledQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("shift.caregiver-cancelled");
    }

    @Bean
    Binding dispatchCaregiverAvailabilityBinding(
            @Qualifier("dispatchCaregiverAvailabilityQueue") Queue dispatchCaregiverAvailabilityQueue,
            TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(dispatchCaregiverAvailabilityQueue)
                .to(homecareEventsExchange)
                .with("caregiver.availability-changed");
    }
}
