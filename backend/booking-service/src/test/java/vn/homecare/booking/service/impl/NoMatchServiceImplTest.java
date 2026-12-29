package vn.homecare.booking.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.request.JoinWaitlistRequest;
import vn.homecare.booking.dto.request.RelaxedSearchRequest;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.NoMatchOptionsResponse;
import vn.homecare.booking.dto.response.WaitlistEntryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingChannel;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.mapper.BookingMapperImpl;
import vn.homecare.booking.mapper.ShiftMapperImpl;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.BookingStatusHistoryRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.service.DispatchAvailabilityService;
import vn.homecare.booking.service.WaitlistService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@ExtendWith(MockitoExtension.class)
class NoMatchServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");

    @Mock
    BookingRepository bookingRepository;

    @Mock
    ShiftRepository shiftRepository;

    @Mock
    BookingStatusHistoryRepository historyRepository;

    @Mock
    WaitlistService waitlistService;

    @Mock
    DispatchAvailabilityService dispatchAvailabilityService;

    @Mock
    OutboxEventRecorder outbox;

    @Mock
    AuditEventRecorder audit;

    NoMatchServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NoMatchServiceImpl(
                bookingRepository,
                shiftRepository,
                historyRepository,
                waitlistService,
                dispatchAvailabilityService,
                new BookingMapperImpl(),
                new ShiftMapperImpl(),
                outbox,
                audit,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("API-SV08-021..023: no-match options, select alternative slot, relaxed search, and booking waitlist")
    void noMatchFlowTransitionsAndEmitsOutbox() {
        UUID customerId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        Booking booking = sampleBooking(bookingId, customerId, BookingStatus.NO_MATCH);
        Shift shift = new Shift(
                UUID.randomUUID(),
                bookingId,
                "SH-0001",
                NOW.plus(4, ChronoUnit.HOURS),
                NOW.plus(8, ChronoUnit.HOURS),
                400_000L,
                null,
                customerId);
        Jwt jwt = customerJwt(customerId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));
        when(dispatchAvailabilityService.availableCount(eq(shift.getId()), any(), any()))
                .thenReturn(2);

        NoMatchOptionsResponse options = service.getNoMatchOptions(jwt, bookingId);
        assertThat(options.alternatives()).hasSize(3);
        assertThat(options.canJoinWaitlist()).isTrue();

        UUID chosenSlot = options.alternatives().getFirst().id();
        BookingResponse afterSlot = service.selectAlternativeSlot(jwt, bookingId, chosenSlot);
        assertThat(afterSlot.status()).isEqualTo("SEARCHING");
        assertThat(shift.getRescheduleCount()).isEqualTo(1);
        verify(outbox).record(eq("Booking"), eq(bookingId), eq("booking.rescheduled"), any());

        booking.transitionTo(BookingStatus.NO_MATCH, customerId);
        BookingResponse afterRelax =
                service.triggerRelaxedSearch(jwt, bookingId, new RelaxedSearchRequest(true, false));
        assertThat(afterRelax.status()).isEqualTo("SEARCHING");
        verify(outbox).record(eq("Booking"), eq(bookingId), eq("booking.relaxed-search"), any());

        when(waitlistService.joinWaitlist(eq(jwt), any(JoinWaitlistRequest.class)))
                .thenReturn(new WaitlistEntryResponse(
                        UUID.randomUUID(),
                        customerId,
                        booking.getCareRecipientId(),
                        booking.getCareServiceId(),
                        shift.getStartAt(),
                        shift.getEndAt(),
                        "GL-QNN",
                        "WAITING",
                        List.of(),
                        List.of(),
                        NOW));
        WaitlistEntryResponse waitlist = service.joinBookingWaitlist(jwt, bookingId);
        assertThat(waitlist.status()).isEqualTo("WAITING");
    }

    @Test
    void noMatchOptionsDoNotInventAvailableCaregivers() {
        UUID customerId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        Booking booking = sampleBooking(bookingId, customerId, BookingStatus.NO_MATCH);
        Shift missed = new Shift(
                UUID.randomUUID(),
                bookingId,
                "SH-MISSED",
                NOW.plus(4, ChronoUnit.HOURS),
                NOW.plus(8, ChronoUnit.HOURS),
                400_000L,
                null,
                customerId);
        missed.cancel("SYSTEM", "NO_MATCH", null);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(missed));

        NoMatchOptionsResponse options = service.getNoMatchOptions(customerJwt(customerId), bookingId);

        assertThat(options.alternatives()).isEmpty();
        assertThat(options.canJoinWaitlist()).isTrue();
    }

    @Test
    @DisplayName("API-SV08-023: từ chối tìm lại khi không chọn tiêu chí nới lỏng nào")
    void triggerRelaxedSearchRequiresAtLeastOneCriterion() {
        UUID customerId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        Booking booking = sampleBooking(bookingId, customerId, BookingStatus.NO_MATCH);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.triggerRelaxedSearch(
                        customerJwt(customerId), bookingId, new RelaxedSearchRequest(false, false)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("tiêu chí");
    }

    private static Booking sampleBooking(UUID id, UUID customerId, BookingStatus status) {
        Booking booking = new Booking(
                id,
                "BK-0001",
                customerId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                BookingType.ONE_TIME,
                1,
                UUID.randomUUID(),
                "[]",
                400_000L,
                null,
                "GL-QNN",
                "12 Nguyễn Tất Thành",
                null,
                BookingChannel.WEB,
                null,
                false,
                NOW.plus(15, ChronoUnit.MINUTES),
                customerId);
        booking.transitionTo(status, customerId);
        return booking;
    }

    private static Jwt customerJwt(UUID accountId) {
        return Jwt.withTokenValue("tok")
                .header("alg", "none")
                .subject(accountId.toString())
                .claim("accountId", accountId.toString())
                .claim("roles", List.of("CUSTOMER"))
                .build();
    }
}
