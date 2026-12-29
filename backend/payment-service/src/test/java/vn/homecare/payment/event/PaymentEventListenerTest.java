package vn.homecare.payment.event;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.IdempotentConsumer;
import vn.homecare.payment.config.PaymentMessagingConfig;
import vn.homecare.payment.service.EarningService;
import vn.homecare.payment.service.PaymentService;
import vn.homecare.payment.service.PenaltyService;
import vn.homecare.payment.service.RefundService;
import vn.homecare.payment.service.RevenueSplitService;

class PaymentEventListenerTest {
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final IdempotentConsumer idempotent = mock(IdempotentConsumer.class);
    private final EarningService earnings = mock(EarningService.class);
    private final RefundService refunds = mock(RefundService.class);
    private final PaymentEventListener listener = new PaymentEventListener(
            idempotent,
            mock(RevenueSplitService.class),
            refunds,
            earnings,
            mock(PenaltyService.class),
            mock(PaymentService.class),
            mapper);

    @Test
    void holdsCaregiverPendingEarningsOnlyWhenSuspensionHasPaymentDispute() {
        UUID caregiverId = UUID.randomUUID();
        doAnswer(invocation -> {
                    ((Runnable) invocation.getArgument(2)).run();
                    return true;
                })
                .when(idempotent)
                .runOnce(any(), eq(PaymentMessagingConfig.QUEUE_CAREGIVER_SUSPENDED), any());

        listener.onCaregiverSuspended(message(caregiverId, true));

        verify(earnings).holdPendingEarningsForSuspendedCaregiver(caregiverId);
    }

    @Test
    void doesNotHoldEarningsWithoutPaymentDispute() {
        UUID caregiverId = UUID.randomUUID();
        doAnswer(invocation -> {
                    ((Runnable) invocation.getArgument(2)).run();
                    return true;
                })
                .when(idempotent)
                .runOnce(any(), eq(PaymentMessagingConfig.QUEUE_CAREGIVER_SUSPENDED), any());

        listener.onCaregiverSuspended(message(caregiverId, false));

        verifyNoInteractions(earnings);
    }

    @Test
    void replacementNoMatchRefundsOnlyTheAffectedShift() {
        UUID bookingId = UUID.randomUUID();
        doAnswer(invocation -> {
                    ((Runnable) invocation.getArgument(2)).run();
                    return true;
                })
                .when(idempotent)
                .runOnce(any(), eq(PaymentMessagingConfig.QUEUE_REPLACEMENT_UNFILLED), any());

        listener.onReplacementUnfilled(
                message("booking.replacement-unfilled", Map.of("bookingId", bookingId, "shiftPriceVnd", 250_000L)));
        verify(refunds).processAutoRefundForBooking(eq(bookingId), eq(250_000L), any());
    }

    @Test
    void initialNoMatchRefundsOnlyTheUnfilledShift() {
        UUID bookingId = UUID.randomUUID();
        doAnswer(invocation -> {
                    ((Runnable) invocation.getArgument(2)).run();
                    return true;
                })
                .when(idempotent)
                .runOnce(any(), eq(PaymentMessagingConfig.QUEUE_BOOKING_NO_MATCH), any());

        listener.onBookingNoMatch(
                message("booking.no-match", Map.of("bookingId", bookingId, "shiftPriceVnd", 250_000L)));

        verify(refunds).processAutoRefundForBooking(eq(bookingId), eq(250_000L), any());
    }

    private Message message(UUID caregiverId, boolean paymentDispute) {
        var event = new EventEnvelope<>(
                UUID.randomUUID(),
                "caregiver.suspended",
                Instant.now(),
                "caregiver-service",
                "test",
                1,
                Map.of("caregiverId", caregiverId, "paymentDispute", paymentDispute));
        return new Message(mapper.writeValueAsBytes(event), new MessageProperties());
    }

    private Message message(String type, Map<String, Object> payload) {
        var event = new EventEnvelope<>(UUID.randomUUID(), type, Instant.now(), "booking-service", "test", 1, payload);
        return new Message(mapper.writeValueAsBytes(event), new MessageProperties());
    }
}
