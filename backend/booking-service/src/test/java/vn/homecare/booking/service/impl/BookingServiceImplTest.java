package vn.homecare.booking.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.booking.client.CareContextView;
import vn.homecare.booking.client.ServiceRequirementView;
import vn.homecare.booking.config.BookingProperties;
import vn.homecare.booking.dto.request.CreateBookingRequest;
import vn.homecare.booking.dto.request.CreateQuoteRequest;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.QuoteLineItemResponse;
import vn.homecare.booking.dto.response.QuoteResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.entity.Quote;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.mapper.BookingMapperImpl;
import vn.homecare.booking.mapper.ShiftMapperImpl;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.BookingStatusHistoryRepository;
import vn.homecare.booking.repository.PrescriptionRepository;
import vn.homecare.booking.repository.QuoteRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.booking.service.SlotHoldService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-12-11T08:00:00Z");

    @Mock
    BookingRepository bookingRepository;

    @Mock
    ShiftRepository shiftRepository;

    @Mock
    QuoteRepository quoteRepository;

    @Mock
    BookingStatusHistoryRepository historyRepository;

    @Mock
    PrescriptionRepository prescriptionRepository;

    @Mock
    BookingContextService bookingContextService;

    @Mock
    SlotHoldService slotHoldService;

    @Mock
    OutboxEventRecorder outbox;

    @Mock
    AuditEventRecorder audit;

    JsonMapper jsonMapper;
    BookingServiceImpl service;

    UUID customerId;
    UUID recipientId;
    UUID serviceId;
    UUID quoteId;
    Jwt customerJwt;

    @BeforeEach
    void setUp() {
        jsonMapper = JsonMapper.builder().build();
        service = new BookingServiceImpl(
                bookingRepository,
                shiftRepository,
                quoteRepository,
                historyRepository,
                prescriptionRepository,
                bookingContextService,
                slotHoldService,
                new BookingMapperImpl(),
                new ShiftMapperImpl(),
                outbox,
                audit,
                new BookingProperties(null, null, null, 30, 4, 60, 12),
                jsonMapper,
                Clock.fixed(NOW, ZoneOffset.UTC));
        customerId = UUID.randomUUID();
        recipientId = UUID.randomUUID();
        serviceId = UUID.randomUUID();
        quoteId = UUID.randomUUID();
        customerJwt = Jwt.withTokenValue("tok")
                .header("alg", "none")
                .subject("sub")
                .claim("accountId", customerId.toString())
                .claim("roles", List.of("CUSTOMER"))
                .build();
    }

    @Test
    @DisplayName("TC-US-05-001-4: tạo đơn từ quote hợp lệ → PENDING_PAYMENT + booking.created")
    void createBookingHappyPath() {
        Instant start = NOW.plus(6, ChronoUnit.HOURS);
        Instant end = start.plus(3, ChronoUnit.HOURS);
        Quote quote = validQuote(start, end, NOW.plus(10, ChronoUnit.MINUTES), false);

        when(quoteRepository.findById(quoteId)).thenReturn(Optional.of(quote));
        when(bookingContextService.requireAccessibleCareContext(customerJwt, recipientId))
                .thenReturn(sampleContext());
        when(bookingContextService.requireServiceRequirements(serviceId))
                .thenReturn(new ServiceRequirementView(
                        serviceId, "CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of()));
        when(shiftRepository.existsOverlappingRecipientShift(any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(bookingRepository.nextBookingCodeSequence()).thenReturn(123L);
        when(shiftRepository.nextShiftCodeSequence()).thenReturn(456L);
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(shiftRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = service.createBooking(
                customerJwt,
                new CreateBookingRequest(quoteId, null, "Gọi trước khi đến", true, false, null, null, null, null));

        assertThat(res.bookingCode()).isEqualTo("BK-000123");
        assertThat(res.status()).isEqualTo("PENDING_PAYMENT");
        assertThat(res.shifts()).hasSize(1);
        assertThat(res.shifts().getFirst().shiftCode()).isEqualTo("SH-000456");
        verify(outbox).record(eq("Booking"), eq(res.id()), eq("booking.created"), any());
        verify(audit).record(eq("BOOKING_CREATED"), eq("Booking"), eq(res.id()), isNull());
    }

    @Test
    @DisplayName("TC-US-05-002-2: chưa tick đồng ý chính sách hủy → CANCELLATION_POLICY_NOT_ACCEPTED")
    void rejectsWithoutPolicyAcceptance() {
        assertThatThrownBy(() -> service.createBooking(
                        customerJwt,
                        new CreateBookingRequest(quoteId, null, null, false, false, null, null, null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("CANCELLATION_POLICY_NOT_ACCEPTED");
    }

    @Test
    @DisplayName("TC-US-05-002-3: quote hết hạn sau 15 phút → QUOTE_EXPIRED")
    void rejectsExpiredQuote() {
        Instant start = NOW.plus(6, ChronoUnit.HOURS);
        Quote expired = validQuote(start, start.plus(2, ChronoUnit.HOURS), NOW.minusSeconds(1), false);
        when(quoteRepository.findById(quoteId)).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.createBooking(
                        customerJwt,
                        new CreateBookingRequest(quoteId, null, null, true, false, null, null, null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("QUOTE_EXPIRED");
    }

    @Test
    @DisplayName("TC-US-05-013-1: người được chăm sóc đã có ca trùng giờ → SLOT_CONFLICT")
    void rejectsOverlappingRecipientShift() {
        Instant start = NOW.plus(6, ChronoUnit.HOURS);
        Instant end = start.plus(2, ChronoUnit.HOURS);
        when(quoteRepository.findById(quoteId))
                .thenReturn(Optional.of(validQuote(start, end, NOW.plusSeconds(300), false)));
        when(bookingContextService.requireAccessibleCareContext(customerJwt, recipientId))
                .thenReturn(sampleContext());
        when(bookingContextService.requireServiceRequirements(serviceId))
                .thenReturn(new ServiceRequirementView(
                        serviceId, "CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of()));
        when(shiftRepository.existsOverlappingRecipientShift(eq(recipientId), eq(start), eq(end), any(), isNull()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.createBooking(
                        customerJwt,
                        new CreateBookingRequest(quoteId, null, null, true, false, null, null, null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("SLOT_CONFLICT");
    }

    @Test
    @DisplayName("TC-US-05-013-2: nhân viên được chọn đang bị giữ chỗ ở Redis → SLOT_CONFLICT")
    void rejectsWhenCaregiverHoldUnavailable() {
        Instant start = NOW.plus(6, ChronoUnit.HOURS);
        Instant end = start.plus(2, ChronoUnit.HOURS);
        UUID caregiverId = UUID.randomUUID();
        when(quoteRepository.findById(quoteId))
                .thenReturn(Optional.of(validQuote(start, end, NOW.plusSeconds(300), false)));
        when(bookingContextService.requireAccessibleCareContext(customerJwt, recipientId))
                .thenReturn(sampleContext());
        when(bookingContextService.requireServiceRequirements(serviceId))
                .thenReturn(new ServiceRequirementView(
                        serviceId, "CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of()));
        when(shiftRepository.existsOverlappingRecipientShift(any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(shiftRepository.existsCaregiverConflict(any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(slotHoldService.acquireHold(eq(caregiverId), eq(start), eq(end), any()))
                .thenReturn(false);

        assertThatThrownBy(() -> service.createBooking(
                        customerJwt,
                        new CreateBookingRequest(quoteId, caregiverId, null, true, false, null, null, null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("SLOT_CONFLICT");
    }

    @Test
    @DisplayName("TC-US-05-012-1: tự động hủy đơn PENDING_PAYMENT quá 15 phút và giải phóng hold")
    void expiresUnpaidBookings() {
        UUID bookingId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        Booking booking = new Booking(
                bookingId,
                "BK-000010",
                customerId,
                recipientId,
                serviceId,
                BookingType.ONE_TIME,
                1,
                quoteId,
                "[]",
                300_000L,
                null,
                "21550",
                "Phường Quy Nhơn Nam",
                null,
                vn.homecare.booking.entity.BookingChannel.WEB,
                caregiverId,
                false,
                NOW.minusSeconds(60),
                customerId);
        Instant start = NOW.plus(6, ChronoUnit.HOURS);
        Instant end = start.plus(2, ChronoUnit.HOURS);
        Shift shift = new Shift(
                UUID.randomUUID(), bookingId, "SH-000010", start, end, 300_000L, NOW.minusSeconds(60), customerId);

        when(bookingRepository.findExpiredPendingPayment(NOW)).thenReturn(List.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));

        int count = service.expirePendingPayments();

        assertThat(count).isEqualTo(1);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(slotHoldService).releaseHold(caregiverId, start, end);
        verify(outbox).record(eq("Booking"), eq(bookingId), eq("booking.cancelled"), any());
    }

    @Test
    @DisplayName("TC-US-05-001-5: payment.succeeded chuyển đơn sang SEARCHING và phát booking.confirmed")
    void handlesPaymentSucceeded() {
        UUID bookingId = UUID.randomUUID();
        Booking booking = new Booking(
                bookingId,
                "BK-000011",
                customerId,
                recipientId,
                serviceId,
                BookingType.ONE_TIME,
                1,
                quoteId,
                "[]",
                300_000L,
                null,
                "21550",
                "Phường Quy Nhơn Nam",
                null,
                vn.homecare.booking.entity.BookingChannel.WEB,
                null,
                false,
                NOW.plusSeconds(600),
                customerId);
        Shift shift = new Shift(
                UUID.randomUUID(),
                bookingId,
                "SH-000011",
                NOW.plus(5, ChronoUnit.HOURS),
                NOW.plus(7, ChronoUnit.HOURS),
                300_000L,
                null,
                customerId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));

        service.handlePaymentSucceeded(bookingId);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.SEARCHING);
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(outbox).record(eq("Booking"), eq(bookingId), eq("booking.confirmed"), captor.capture());
    }

    @Test
    @DisplayName("US-05-001: DISPATCHER đặt hộ không truyền customerAccountId → lấy từ careContext")
    void dispatcherAssistedBookingUsesContextCustomerIdWhenOmitted() {
        UUID dispatcherId = UUID.randomUUID();
        Jwt dispatcherJwt = Jwt.withTokenValue("tok-disp")
                .header("alg", "none")
                .subject("disp-sub")
                .claim("accountId", dispatcherId.toString())
                .claim("roles", List.of("DISPATCHER"))
                .build();
        Instant start = NOW.plus(6, ChronoUnit.HOURS);
        Instant end = start.plus(3, ChronoUnit.HOURS);
        Quote quote = validQuote(start, end, NOW.plus(10, ChronoUnit.MINUTES), false);

        when(quoteRepository.findById(quoteId)).thenReturn(Optional.of(quote));
        when(bookingContextService.requireAccessibleCareContext(dispatcherJwt, recipientId))
                .thenReturn(sampleContext());
        when(bookingContextService.requireServiceRequirements(serviceId))
                .thenReturn(new ServiceRequirementView(
                        serviceId, "CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of()));
        when(shiftRepository.existsOverlappingRecipientShift(any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(bookingRepository.nextBookingCodeSequence()).thenReturn(200L);
        when(shiftRepository.nextShiftCodeSequence()).thenReturn(300L);
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(shiftRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = service.createBooking(
                dispatcherJwt,
                new CreateBookingRequest(quoteId, null, "Khách gọi hotline", true, false, null, null, null, null));

        assertThat(res.customerId()).isEqualTo(customerId);
        assertThat(res.channel()).isEqualTo("PHONE");
        ArgumentCaptor<Booking> savedBookingCaptor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(savedBookingCaptor.capture());
        assertThat(savedBookingCaptor.getValue().getCustomerId()).isEqualTo(customerId);
        assertThat(savedBookingCaptor.getValue().getCreatedBy()).isEqualTo(dispatcherId);
    }

    private Quote validQuote(Instant start, Instant end, Instant expiresAt, boolean medicalOrder) {
        CreateQuoteRequest req =
                new CreateQuoteRequest(recipientId, serviceId, "ONE_TIME", start, end, "HOUR", null, null, null);
        QuoteResponse resp = new QuoteResponse(
                quoteId,
                recipientId,
                serviceId,
                "ONE_TIME",
                start,
                end,
                "21550",
                120_000L,
                360_000L,
                0L,
                List.of(new QuoteLineItemResponse("BASE", "Giá cơ bản", 360_000L, null)),
                0L,
                10_000L,
                370_000L,
                1,
                Map.of("gt24hRefundPct", 100),
                medicalOrder,
                expiresAt);
        return new Quote(
                quoteId,
                customerId,
                recipientId,
                serviceId,
                BookingType.ONE_TIME,
                1,
                jsonMapper.writeValueAsString(req),
                jsonMapper.writeValueAsString(resp),
                370_000L,
                expiresAt);
    }

    private CareContextView sampleContext() {
        return new CareContextView(
                recipientId,
                customerId,
                customerId,
                "Bà Lan",
                "ELDERLY",
                "ASSISTED",
                "ALERT",
                "PARTIAL",
                false,
                false,
                true,
                false,
                null,
                List.of(),
                "HOME",
                "21550",
                13.75,
                109.21,
                false,
                null,
                null,
                null,
                null,
                null,
                Map.of(),
                List.of(new CareContextView.CareContextEmergencyContactView(
                        "Anh Tuấn", "0912345678", "Con", (short) 1, true)));
    }
}
