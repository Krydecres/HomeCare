package vn.homecare.caregiver.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CaregiverEventConfiguration {
    @Bean
    Queue caregiverShiftCompletedQueue() {
        return QueueBuilder.durable("caregiver.shift.completed").build();
    }

    @Bean
    Queue caregiverReviewSubmittedQueue() {
        return QueueBuilder.durable("caregiver.review.submitted").build();
    }

    @Bean
    Queue caregiverIncidentClosedQueue() {
        return QueueBuilder.durable("caregiver.incident.closed").build();
    }

    @Bean
    Queue caregiverShiftStartedQueue() {
        return QueueBuilder.durable("caregiver.shift.started").build();
    }

    @Bean
    Queue caregiverShiftCancellationQueue() {
        return QueueBuilder.durable("caregiver.shift.cancellation").build();
    }

    @Bean
    Binding caregiverShiftCompletedBinding(
            @Qualifier("caregiverShiftCompletedQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("shift.completed");
    }

    @Bean
    Binding caregiverReviewSubmittedBinding(
            @Qualifier("caregiverReviewSubmittedQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("review.submitted");
    }

    @Bean
    Binding caregiverIncidentClosedBinding(
            @Qualifier("caregiverIncidentClosedQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("incident.closed");
    }

    @Bean
    Binding caregiverShiftStartedBinding(
            @Qualifier("caregiverShiftStartedQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("shift.started");
    }

    @Bean
    Binding caregiverShiftCancellationBinding(
            @Qualifier("caregiverShiftCancellationQueue") Queue queue, TopicExchange homecareEventsExchange) {
        return BindingBuilder.bind(queue).to(homecareEventsExchange).with("shift.caregiver-cancelled");
    }
}
