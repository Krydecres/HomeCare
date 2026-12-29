package vn.homecare.booking.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.times;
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
import vn.homecare.booking.dto.request.RebookRequest;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.PlannedShiftResponse;
import vn.homecare.booking.dto.response.QuoteLineItemResponse;
import vn.homecare.booking.dto.response.QuoteResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingChannel;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.entity.Quote;
import vn.homecare.booking.entity.RecurrenceRule;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.mapper.BookingMapperImpl;
import vn.homecare.booking.mapper.ShiftMapperImpl;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.BookingStatusHistoryRepository;
import vn.homecare.booking.repository.PrescriptionRepository;
import vn.homecare.booking.repository.QuoteRepository;
import vn.homecare.booking.repository.RecurrenceRuleRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.booking.service.QuoteService;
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
    RecurrenceRuleRepository recurrenceRuleRepository;

    @Mock
    BookingContextService bookingContextService;

    @Mock
    QuoteService quoteService;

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
        BookingProperties props = new BookingProperties(null, null, null, 30, 4, 60, 12);
        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new BookingServiceImpl(
                bookingRepository,
                shiftRepository,
                quoteRepository,
                historyRepository,
                prescriptionRepository,
                recurrenceRuleRepository,
                bookingContextService,
                new ShiftPlanningServiceImpl(props, fixedClock),
                quoteService,
                slotHoldService,
                new BookingMapperImpl(),
                new ShiftMapperImpl(),
                outbox,
                audit,
                props,
                jsonMapper,
                fixedClock);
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
    void recurringBackupIsVisibleOnlyAfterCustomerConsent() {
        UUID bookingId = UUID.randomUUID();
        UUID backupId = UUID.randomUUID();
        UUID backupAccountId = UUID.randomUUID();
        Booking booking = new Booking(
                bookingId,
                "BK-000012",
                customerId,
                recipientId,
                serviceId,
                BookingType.RECURRING,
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
                "SH-000012",
                NOW.plus(5, ChronoUnit.HOURS),
                NOW.plus(7, ChronoUnit.HOURS),
                300_000L,
                null,
                customerId);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));

        service.handleRecurringBackupProposed(bookingId, backupId, backupAccountId);
        assertThat(shift.getBackupCaregiverId()).isNull();

        booking.setAcceptBackupCaregiver(true);
        service.handleRecurringBackupProposed(bookingId, backupId, backupAccountId);
        assertThat(shift.getBackupCaregiverId()).isEqualTo(backupId);
        assertThat(shift.getBackupCaregiverAccountId()).isEqualTo(backupAccountId);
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

    @Test
    @DisplayName("US-05-003: tạo đơn RECURRING sinh nhiều ca + RecurrenceRule + chia tổng tiền chuẩn xác")
    void createRecurringBookingPersistsMultipleShiftsAndRule() {
        Instant start = Instant.parse("2026-12-14T01:00:00Z"); // Monday 08:00 VN
        Instant end = start.plus(4, ChronoUnit.HOURS);
        CreateQuoteRequest req = new CreateQuoteRequest(
                recipientId,
                serviceId,
                "RECURRING",
                start,
                end,
                "HOUR",
                null,
                null,
                null,
                List.of("MONDAY", "WEDNESDAY", "FRIDAY"),
                java.time.LocalDate.of(2026, 12, 20),
                false);
        List<PlannedShiftResponse> slots = List.of(
                new PlannedShiftResponse(start, end),
                new PlannedShiftResponse(start.plus(2, ChronoUnit.DAYS), end.plus(2, ChronoUnit.DAYS)),
                new PlannedShiftResponse(start.plus(4, ChronoUnit.DAYS), end.plus(4, ChronoUnit.DAYS)));
        QuoteResponse resp = new QuoteResponse(
                quoteId,
                recipientId,
                serviceId,
                "RECURRING",
                start,
                end.plus(4, ChronoUnit.DAYS),
                "21550",
                100_000L,
                1_000_000L,
                0L,
                List.of(new QuoteLineItemResponse("BASE", "Giá cơ bản", 1_000_000L, null)),
                0L,
                0L,
                1_000_000L,
                2,
                Map.of("gt24hRefundPct", 100),
                false,
                NOW.plus(10, ChronoUnit.MINUTES),
                slots,
                3,
                null);
        Quote recurringQuote = new Quote(
                quoteId,
                customerId,
                recipientId,
                serviceId,
                BookingType.RECURRING,
                2,
                jsonMapper.writeValueAsString(req),
                jsonMapper.writeValueAsString(resp),
                1_000_000L,
                NOW.plus(10, ChronoUnit.MINUTES));

        when(quoteRepository.findById(quoteId)).thenReturn(Optional.of(recurringQuote));
        when(bookingContextService.requireAccessibleCareContext(customerJwt, recipientId))
                .thenReturn(sampleContext());
        when(bookingContextService.requireServiceRequirements(serviceId))
                .thenReturn(new ServiceRequirementView(
                        serviceId, "CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of()));
        when(shiftRepository.existsOverlappingRecipientShift(any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(bookingRepository.nextBookingCodeSequence()).thenReturn(500L);
        when(shiftRepository.nextShiftCodeSequence()).thenReturn(501L, 502L, 503L);
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(shiftRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = service.createBooking(
                customerJwt,
                new CreateBookingRequest(
                        quoteId, null, "Lịch T2-T4-T6", true, false, null, null, null, null, null, true));

        assertThat(res.shifts()).hasSize(3);
        assertThat(res.rrule()).isEqualTo("FREQ=WEEKLY;BYDAY=MO,WE,FR");
        ArgumentCaptor<Booking> recurringBooking = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(recurringBooking.capture());
        assertThat(recurringBooking.getValue().isAcceptBackupCaregiver()).isTrue();
        assertThat(res.shifts().stream().mapToLong(s -> s.priceVnd()).sum()).isEqualTo(1_000_000L);
        verify(recurrenceRuleRepository).save(any(RecurrenceRule.class));
    }

    @Test
    @DisplayName("US-05-014: đặt lại nhanh kiểm tra nhân viên cũ còn rảnh hay bận")
    void rebookClearsBusyCaregiverAndDelegatesToQuote() {
        UUID bookingId = UUID.randomUUID();
        UUID oldCaregiver = UUID.randomUUID();
        Booking old = new Booking(
                bookingId,
                "BK-000088",
                customerId,
                recipientId,
                serviceId,
                BookingType.ONE_TIME,
                2,
                quoteId,
                "[]",
                300_000L,
                null,
                "21550",
                "Nhà riêng",
                null,
                vn.homecare.booking.entity.BookingChannel.WEB,
                oldCaregiver,
                false,
                null,
                customerId);
        Instant start = NOW.plus(24, ChronoUnit.HOURS);
        Instant end = start.plus(3, ChronoUnit.HOURS);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(old));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of());
        when(shiftRepository.existsCaregiverConflict(eq(oldCaregiver), any(), any(), any(), any()))
                .thenReturn(true);
        QuoteResponse stubQuote = new QuoteResponse(
                UUID.randomUUID(),
                recipientId,
                serviceId,
                "ONE_TIME",
                start,
                end,
                "21550",
                100_000L,
                300_000L,
                0L,
                List.of(),
                0L,
                0L,
                300_000L,
                2,
                Map.of(),
                false,
                NOW.plus(15, ChronoUnit.MINUTES));
        when(quoteService.createQuote(eq(customerJwt), any())).thenReturn(stubQuote);

        QuoteResponse result = service.rebook(customerJwt, bookingId, new RebookRequest(start, end, true));

        assertThat(result.quoteId()).isEqualTo(stubQuote.quoteId());
        ArgumentCaptor<CreateQuoteRequest> captor = ArgumentCaptor.forClass(CreateQuoteRequest.class);
        verify(quoteService).createQuote(eq(customerJwt), captor.capture());
        assertThat(captor.getValue().selectedCaregiverId()).isNull();
    }

    @Test
    @DisplayName("API-SV08-024 / API-SV09-011: kiểm tra quyền xem hồ sơ & chọn nhân viên nội bộ")
    void internalProfileAndSelectionAccessChecks() {
        UUID bookingId = UUID.randomUUID();
        UUID assignedCaregiver = UUID.randomUUID();
        UUID otherCaregiver = UUID.randomUUID();
        Booking booking = new Booking(
                bookingId,
                "BK-000099",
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
                "Nhà riêng",
                null,
                vn.homecare.booking.entity.BookingChannel.WEB,
                null,
                false,
                null,
                customerId);
        booking.transitionTo(BookingStatus.CONFIRMED, customerId);
        Shift shift = new Shift(
                UUID.randomUUID(),
                bookingId,
                "SH-000099",
                NOW.plus(2, ChronoUnit.HOURS),
                NOW.plus(6, ChronoUnit.HOURS),
                300_000L,
                null,
                customerId);
        shift.assignCaregiver(assignedCaregiver, null, customerId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));

        assertThat(service.canViewCaregiverProfile(bookingId, customerId, assignedCaregiver))
                .isTrue();
        assertThat(service.canViewCaregiverProfile(bookingId, customerId, otherCaregiver))
                .isFalse();
        assertThat(service.canViewCaregiverProfile(bookingId, UUID.randomUUID(), assignedCaregiver))
                .isFalse();
        assertThat(service.canSelectCaregiver(bookingId, customerId)).isTrue();
        assertThat(service.canSelectCaregiver(bookingId, UUID.randomUUID())).isFalse();

        booking.transitionTo(BookingStatus.CANCELLED, customerId);
        assertThat(service.canSelectCaregiver(bookingId, customerId)).isFalse();
    }

    @Test
    @DisplayName(
            "US-05-007 / US-10-015: dispatch.assigned lưu cả caregiverId (mã hồ sơ) và caregiverAccountId; shift.completed phát đúng mã hồ sơ")
    void dispatchAssignedStoresBothCaregiverIdsAndShiftCompletedEmitsProfileId() {
        UUID bookingId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID caregiverProfileId = UUID.fromString("44440000-0000-7000-8000-000000000001");
        UUID caregiverAccountId = UUID.fromString("11110000-0000-7000-8000-000000000004");

        Booking booking = new Booking(
                bookingId,
                "BK-000105",
                customerId,
                recipientId,
                serviceId,
                BookingType.ONE_TIME,
                1,
                null,
                "[]",
                500_000L,
                null,
                "GL-QNN",
                "Phường Quy Nhơn Nam",
                null,
                BookingChannel.WEB,
                null,
                false,
                null,
                customerId);
        booking.transitionTo(BookingStatus.SEARCHING, customerId);

        Shift shift = new Shift(
                shiftId,
                bookingId,
                "SH-000105",
                NOW.plus(2, ChronoUnit.HOURS),
                NOW.plus(6, ChronoUnit.HOURS),
                500_000L,
                null,
                customerId);

        when(shiftRepository.findById(shiftId)).thenReturn(Optional.of(shift));
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));

        service.handleDispatchAssigned(shiftId, caregiverProfileId, caregiverAccountId, null, null, 50_000L);

        assertThat(shift.getCaregiverId()).isEqualTo(caregiverProfileId);
        assertThat(shift.getCaregiverAccountId()).isEqualTo(caregiverAccountId);
        assertThat(shift.getIncentiveVnd()).isEqualTo(50_000L);
        assertThat(shift.isAssignedToAccount(caregiverAccountId)).isTrue();
        assertThat(shift.isAssignedToAccount(caregiverProfileId)).isFalse();
        assertThat(shift.isAssignedToAccount(UUID.randomUUID())).isFalse();
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);

        service.handleCareCheckedOut(shiftId);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> payloadCaptor = ArgumentCaptor.forClass(Map.class);
        verify(outbox).record(eq("Booking"), eq(shiftId), eq("shift.completed"), payloadCaptor.capture());
        assertThat(payloadCaptor.getValue().get("caregiverId")).isEqualTo(caregiverProfileId);
        assertThat(payloadCaptor.getValue().get("caregiverAccountId")).isEqualTo(caregiverAccountId);
    }

    @Test
    void noMatchInRecurringBookingRefundsOnlyAffectedShiftAndKeepsSeries() {
        UUID bookingId = UUID.randomUUID();
        UUID missedShiftId = UUID.randomUUID();
        Booking booking = new Booking(
                bookingId,
                "BK-SERIES",
                customerId,
                recipientId,
                serviceId,
                BookingType.RECURRING,
                2,
                null,
                "[]",
                500_000L,
                null,
                "GL-QNN",
                "Phường Quy Nhơn Nam",
                null,
                BookingChannel.WEB,
                null,
                false,
                null,
                customerId);
        booking.transitionTo(BookingStatus.SEARCHING, customerId);
        Shift missed = new Shift(
                missedShiftId,
                bookingId,
                "SH-MISSED",
                NOW.plusSeconds(86400),
                NOW.plusSeconds(90000),
                250_000L,
                null,
                customerId);
        Shift next = new Shift(
                UUID.randomUUID(),
                bookingId,
                "SH-NEXT",
                NOW.plusSeconds(172800),
                NOW.plusSeconds(176400),
                250_000L,
                null,
                customerId);
        when(shiftRepository.findById(missedShiftId)).thenReturn(Optional.of(missed));
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(missed, next));

        service.handleDispatchNoMatch(bookingId, missedShiftId);
        service.handleDispatchNoMatch(bookingId, missedShiftId);

        assertThat(missed.getStatus()).isEqualTo(vn.homecare.booking.entity.ShiftStatus.CANCELLED);
        assertThat(next.getStatus()).isEqualTo(vn.homecare.booking.entity.ShiftStatus.SCHEDULED);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.SEARCHING);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> payload = ArgumentCaptor.forClass(Map.class);
        verify(outbox, times(1)).record(eq("Shift"), eq(missedShiftId), eq("booking.no-match"), payload.capture());
        assertThat(payload.getValue().get("shiftPriceVnd")).isEqualTo(250_000L);
        assertThat(payload.getValue().get("customerAccountId")).isEqualTo(customerId);
    }

    @Test
    void replacementMarksOldShiftAndIgnoresLateEventAfterReassignment() {
        UUID bookingId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID oldCaregiver = UUID.randomUUID();
        UUID newCaregiver = UUID.randomUUID();
        Booking booking = new Booking(
                bookingId,
                "BK-REPLACE",
                customerId,
                recipientId,
                serviceId,
                BookingType.ONE_TIME,
                1,
                null,
                "[]",
                500_000L,
                null,
                "GL-QNN",
                "Phường Quy Nhơn Nam",
                null,
                BookingChannel.WEB,
                null,
                false,
                null,
                customerId);
        booking.transitionTo(BookingStatus.SEARCHING, customerId);
        booking.transitionTo(BookingStatus.CONFIRMED, null);
        Shift shift = new Shift(
                shiftId,
                bookingId,
                "SH-REPLACE",
                NOW.plusSeconds(86400),
                NOW.plusSeconds(90000),
                500_000L,
                null,
                customerId);
        shift.assignCaregiver(oldCaregiver, null, null);
        when(shiftRepository.findById(shiftId)).thenReturn(Optional.of(shift));
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        service.handleDispatchReplacementNeeded(shiftId, oldCaregiver, "CAREGIVER_SUSPENDED");
        assertThat(shift.getStatus()).isEqualTo(vn.homecare.booking.entity.ShiftStatus.REPLACED);
        assertThat(shift.getCaregiverId()).isNull();
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.SEARCHING);
        verify(outbox).record(eq("Shift"), eq(shiftId), eq("shift.replacement-started"), any());

        shift.assignCaregiver(newCaregiver, null, null);
        service.handleDispatchReplacementNeeded(shiftId, oldCaregiver, "CAREGIVER_SUSPENDED");
        assertThat(shift.getCaregiverId()).isEqualTo(newCaregiver);
    }

    @Test
    void unfilledReplacementEmitsVoucherEventForAffectedShiftPrice() {
        UUID bookingId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        UUID oldCaregiver = UUID.randomUUID();
        Booking booking = new Booking(
                bookingId,
                "BK-UNFILLED",
                customerId,
                recipientId,
                serviceId,
                BookingType.ONE_TIME,
                1,
                null,
                "[]",
                800_000L,
                null,
                "GL-QNN",
                "Phường Quy Nhơn Nam",
                null,
                BookingChannel.WEB,
                null,
                false,
                null,
                customerId);
        booking.transitionTo(BookingStatus.SEARCHING, customerId);
        Shift shift = new Shift(
                shiftId,
                bookingId,
                "SH-UNFILLED",
                NOW.plusSeconds(86400),
                NOW.plusSeconds(90000),
                800_000L,
                null,
                customerId);
        shift.assignCaregiver(oldCaregiver, null, null);
        when(shiftRepository.findById(shiftId)).thenReturn(Optional.of(shift));
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        service.handleDispatchReplacementNoMatch(bookingId, shiftId, oldCaregiver);

        assertThat(shift.getStatus()).isEqualTo(vn.homecare.booking.entity.ShiftStatus.REPLACED);
        ArgumentCaptor<Map<String, Object>> payload = ArgumentCaptor.forClass(Map.class);
        verify(outbox).record(eq("Shift"), eq(shiftId), eq("booking.replacement-unfilled"), payload.capture());
        assertThat(payload.getValue())
                .containsEntry("shiftPriceVnd", 800_000L)
                .containsEntry("customerAccountId", customerId);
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
