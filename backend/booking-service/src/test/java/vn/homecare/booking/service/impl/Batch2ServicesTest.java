package vn.homecare.booking.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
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
import vn.homecare.booking.client.PriceQuoteView;
import vn.homecare.booking.client.ServiceRequirementView;
import vn.homecare.booking.config.BookingProperties;
import vn.homecare.booking.dto.request.CancelBookingRequest;
import vn.homecare.booking.dto.request.CaregiverCancelShiftRequest;
import vn.homecare.booking.dto.request.ExtendShiftRequest;
import vn.homecare.booking.dto.request.JoinWaitlistRequest;
import vn.homecare.booking.dto.request.RescheduleBookingRequest;
import vn.homecare.booking.dto.request.UploadPrescriptionRequest;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.CalendarFeedTokenResponse;
import vn.homecare.booking.dto.response.CancellationResultResponse;
import vn.homecare.booking.dto.response.PrescriptionResponse;
import vn.homecare.booking.dto.response.ShiftResponse;
import vn.homecare.booking.dto.response.WaitlistEntryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingChannel;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.entity.CalendarFeedToken;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;
import vn.homecare.booking.mapper.BookingMapperImpl;
import vn.homecare.booking.mapper.ShiftMapperImpl;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.BookingStatusHistoryRepository;
import vn.homecare.booking.repository.CalendarFeedTokenRepository;
import vn.homecare.booking.repository.PrescriptionRepository;
import vn.homecare.booking.repository.RecurrenceRuleRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.repository.WaitlistEntryRepository;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.booking.service.SlotHoldService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@ExtendWith(MockitoExtension.class)
class Batch2ServicesTest {

    private static final Instant NOW = Instant.parse("2026-12-11T08:00:00Z");

    @Mock
    BookingRepository bookingRepository;

    @Mock
    ShiftRepository shiftRepository;

    @Mock
    BookingStatusHistoryRepository historyRepository;

    @Mock
    RecurrenceRuleRepository recurrenceRuleRepository;

    @Mock
    PrescriptionRepository prescriptionRepository;

    @Mock
    WaitlistEntryRepository waitlistEntryRepository;

    @Mock
    CalendarFeedTokenRepository tokenRepository;

    @Mock
    BookingContextService bookingContextService;

    @Mock
    SlotHoldService slotHoldService;

    @Mock
    OutboxEventRecorder outbox;

    @Mock
    AuditEventRecorder audit;

    Clock fixedClock;
    BookingProperties props;
    CancellationServiceImpl cancellationService;
    RescheduleServiceImpl rescheduleService;
    PrescriptionServiceImpl prescriptionService;
    ShiftServiceImpl shiftService;
    WaitlistServiceImpl waitlistService;
    CalendarFeedServiceImpl calendarFeedService;

    UUID customerId;
    UUID caregiverId;
    UUID recipientId;
    UUID serviceId;
    UUID bookingId;
    UUID shiftId;
    Jwt customerJwt;
    Jwt caregiverJwt;

    @BeforeEach
    void setUp() {
        fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        props = new BookingProperties(null, null, null, 30, 4, 60, 12);
        BookingMapperImpl bookingMapper = new BookingMapperImpl();
        ShiftMapperImpl shiftMapper = new ShiftMapperImpl();

        cancellationService = new CancellationServiceImpl(
                bookingRepository, shiftRepository, historyRepository, slotHoldService, outbox, audit, fixedClock);
        rescheduleService = new RescheduleServiceImpl(
                bookingRepository,
                shiftRepository,
                recurrenceRuleRepository,
                historyRepository,
                bookingContextService,
                slotHoldService,
                bookingMapper,
                shiftMapper,
                props,
                outbox,
                audit,
                fixedClock);
        prescriptionService = new PrescriptionServiceImpl(
                bookingRepository, prescriptionRepository, shiftRepository, bookingMapper, audit, fixedClock);
        shiftService = new ShiftServiceImpl(
                shiftRepository,
                bookingRepository,
                historyRepository,
                bookingContextService,
                shiftMapper,
                props,
                outbox,
                audit,
                fixedClock);
        waitlistService = new WaitlistServiceImpl(waitlistEntryRepository, bookingContextService, outbox, fixedClock);
        calendarFeedService =
                new CalendarFeedServiceImpl(tokenRepository, shiftRepository, bookingRepository, fixedClock);

        customerId = UUID.randomUUID();
        caregiverId = UUID.randomUUID();
        recipientId = UUID.randomUUID();
        serviceId = UUID.randomUUID();
        bookingId = UUID.randomUUID();
        shiftId = UUID.randomUUID();

        customerJwt = jwt(customerId, "CUSTOMER");
        caregiverJwt = jwt(caregiverId, "CAREGIVER");
    }

    @Test
    @DisplayName("US-05-008: hủy 4–24h hoàn 70%, chia phí 20% nhân viên & 10% nền tảng")
    void cancellationBetween4And24HoursSplitsFeeWithCaregiver() {
        Booking booking = confirmedBooking(BookingType.ONE_TIME, 1_000_000L);
        Shift shift = assignedShift(NOW.plus(10, ChronoUnit.HOURS), NOW.plus(14, ChronoUnit.HOURS), 1_000_000L);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));

        CancellationResultResponse res = cancellationService.cancelBooking(
                customerJwt, bookingId, new CancelBookingRequest(null, "Bận việc đột xuất", "CUSTOMER_CHANGE", false));

        assertThat(res.refundPercent()).isEqualTo(70);
        assertThat(res.refundAmountVnd()).isEqualTo(700_000L);
        assertThat(res.cancellationFeeVnd()).isEqualTo(300_000L);
        assertThat(res.caregiverCompensationVnd()).isEqualTo(200_000L);
        assertThat(res.platformFeeVnd()).isEqualTo(100_000L);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(outbox).record(eq("Booking"), eq(bookingId), eq("booking.cancelled"), any());
    }

    @Test
    @DisplayName("US-05-008 / US-05-016: nhập viện hoặc xuất viện sớm miễn phí hủy (hoàn 100%)")
    void hospitalDischargeWaivesCancellationFee() {
        Booking booking = confirmedBooking(BookingType.HOSPITAL_SITTING, 500_000L);
        Shift shift = assignedShift(NOW.plus(2, ChronoUnit.HOURS), NOW.plus(10, ChronoUnit.HOURS), 500_000L);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));

        CancellationResultResponse res = cancellationService.cancelBooking(
                customerJwt,
                bookingId,
                new CancelBookingRequest(null, "Bệnh nhân xuất viện sớm", "EARLY_HOSPITAL_DISCHARGE", true));

        assertThat(res.previewOnly()).isTrue();
        assertThat(res.refundPercent()).isEqualTo(100);
        assertThat(res.cancellationFeeVnd()).isZero();
        verify(outbox, never()).record(any(), any(), any(), any());
    }

    @Test
    @DisplayName("US-05-008: ca đang CHECKED_IN → chặn ALREADY_STARTED")
    void cancellationRejectsStartedShift() {
        Booking booking = confirmedBooking(BookingType.ONE_TIME, 300_000L);
        Shift shift = assignedShift(NOW.minus(1, ChronoUnit.HOURS), NOW.plus(2, ChronoUnit.HOURS), 300_000L);
        shift.updateStatus(ShiftStatus.CHECKED_IN, caregiverId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));

        assertThatThrownBy(() -> cancellationService.cancelBooking(
                        customerJwt, bookingId, new CancelBookingRequest(null, "Muốn hủy", null, false)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("ALREADY_STARTED");
    }

    @Test
    @DisplayName("US-05-009: dời lịch > 24h thành công, sau đó lần 2 → RESCHEDULE_TOO_LATE")
    void rescheduleOnceAndRejectSecondAttempt() {
        Booking booking = confirmedBooking(BookingType.ONE_TIME, 400_000L);
        Shift shift = assignedShift(NOW.plus(48, ChronoUnit.HOURS), NOW.plus(52, ChronoUnit.HOURS), 400_000L);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(shift));
        when(shiftRepository.existsOverlappingRecipientShiftExcludingShift(any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(shiftRepository.existsCaregiverConflictExcludingShift(any(), any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(slotHoldService.acquireHold(eq(caregiverId), any(), any(), eq(bookingId)))
                .thenReturn(true);
        when(bookingContextService.requireServiceRequirements(serviceId))
                .thenReturn(new ServiceRequirementView(
                        serviceId, "CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of()));
        when(bookingContextService.calculatePriceQuote(any()))
                .thenReturn(new PriceQuoteView(
                        serviceId, "HOUR", 4, 1, 120_000L, 480_000L, 0L, List.of(), 0L, 10_000L, 490_000L, 2));

        Instant newStart = NOW.plus(72, ChronoUnit.HOURS);
        Instant newEnd = newStart.plus(4, ChronoUnit.HOURS);
        BookingResponse res = rescheduleService.reschedule(
                customerJwt,
                bookingId,
                new RescheduleBookingRequest(shiftId, newStart, newEnd, true, "Đổi sang thứ Bảy"));

        assertThat(res.totalVnd()).isEqualTo(490_000L);
        assertThat(shift.getRescheduleCount()).isEqualTo(1);
        verify(outbox).record(eq("Booking"), eq(bookingId), eq("booking.rescheduled"), any());

        assertThatThrownBy(() -> rescheduleService.reschedule(
                        customerJwt,
                        bookingId,
                        new RescheduleBookingRequest(
                                shiftId,
                                newStart.plus(24, ChronoUnit.HOURS),
                                newEnd.plus(24, ChronoUnit.HOURS),
                                true,
                                "Lần 2")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("RESCHEDULE_TOO_LATE");
    }

    @Test
    @DisplayName("US-05-015: upload y lệnh sai định dạng hoặc quá hạn 30 ngày bị chặn")
    void prescriptionValidatesFileTypeAndExpiry() {
        Booking booking = confirmedBooking(BookingType.ONE_TIME, 300_000L);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(prescriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> prescriptionService.uploadPrescription(
                        customerJwt,
                        bookingId,
                        new UploadPrescriptionRequest(
                                "rx/bad.exe",
                                "application/octet-stream",
                                "BS Minh",
                                "BV Gia Lai",
                                LocalDate.of(2026, 12, 10),
                                LocalDate.of(2026, 12, 20),
                                null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("FILE_TYPE_NOT_ALLOWED");

        assertThatThrownBy(() -> prescriptionService.uploadPrescription(
                        customerJwt,
                        bookingId,
                        new UploadPrescriptionRequest(
                                "rx/old.pdf",
                                "application/pdf",
                                "BS Minh",
                                "BV Gia Lai",
                                LocalDate.of(2026, 10, 1),
                                LocalDate.of(2026, 12, 20),
                                null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("PRESCRIPTION_EXPIRED");

        PrescriptionResponse ok = prescriptionService.uploadPrescription(
                customerJwt,
                bookingId,
                new UploadPrescriptionRequest(
                        "rx/valid.pdf",
                        "application/pdf",
                        "BS Minh",
                        "BV Gia Lai",
                        LocalDate.of(2026, 12, 9),
                        LocalDate.of(2026, 12, 18),
                        "Thay băng ngày 1 lần"));
        assertThat(ok.fileKey()).isEqualTo("rx/valid.pdf");
    }

    @Test
    @DisplayName("US-05-010: gia hạn ca CHECKED_IN thêm 60 phút, chặn vượt quá 12h (EXCEEDS_WORK_LIMIT)")
    void extendShiftHappyPathAndLimitCheck() {
        Booking booking = confirmedBooking(BookingType.ONE_TIME, 400_000L);
        Shift shift = assignedShift(NOW.minus(1, ChronoUnit.HOURS), NOW.plus(10, ChronoUnit.HOURS), 400_000L); // 11h
        shift.updateStatus(ShiftStatus.CHECKED_IN, caregiverId);

        when(shiftRepository.findById(shiftId)).thenReturn(Optional.of(shift));
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(shiftRepository.existsCaregiverConflictExcludingShift(any(), any(), any(), any(), any(), any()))
                .thenReturn(false);
        when(bookingContextService.requireServiceRequirements(serviceId))
                .thenReturn(new ServiceRequirementView(
                        serviceId, "CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of()));
        when(bookingContextService.calculatePriceQuote(any()))
                .thenReturn(new PriceQuoteView(
                        serviceId, "HOUR", 1, 1, 120_000L, 120_000L, 0L, List.of(), 0L, 0L, 120_000L, 2));

        ShiftResponse extended = shiftService.extendShift(customerJwt, shiftId, new ExtendShiftRequest(60, true));
        assertThat(extended.extendedMinutes()).isEqualTo(60); // total now 12h
        assertThat(extended.priceVnd()).isEqualTo(520_000L);
        verify(outbox).record(eq("Shift"), eq(shiftId), eq("shift.extended"), any());

        assertThatThrownBy(() -> shiftService.extendShift(customerJwt, shiftId, new ExtendShiftRequest(30, true)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("EXCEEDS_WORK_LIMIT");
    }

    @Test
    @DisplayName("US-06-010: nhân viên không thể tự hủy sát < 2h kể cả khẩn cấp; hủy hợp lệ → REPLACED")
    void caregiverCancelShiftEnforcesWindow() {
        Booking booking = confirmedBooking(BookingType.ONE_TIME, 300_000L);
        Shift lateShift = assignedShift(NOW.plus(60, ChronoUnit.MINUTES), NOW.plus(180, ChronoUnit.MINUTES), 300_000L);
        when(shiftRepository.findById(shiftId)).thenReturn(Optional.of(lateShift));
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> shiftService.caregiverCancelShift(
                        caregiverJwt, shiftId, new CaregiverCancelShiftRequest("Có việc riêng", false)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("TOO_LATE_TO_CANCEL");
        assertThatThrownBy(() -> shiftService.caregiverCancelShift(
                        caregiverJwt, shiftId, new CaregiverCancelShiftRequest("Ốm đột xuất", true)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("TOO_LATE_TO_CANCEL");

        Shift normalShift = assignedShift(NOW.plus(10, ChronoUnit.HOURS), NOW.plus(14, ChronoUnit.HOURS), 300_000L);
        UUID backup = UUID.randomUUID();
        normalShift.assignCaregiver(
                normalShift.getCaregiverId(), normalShift.getCaregiverAccountId(), backup, UUID.randomUUID(), null);
        when(shiftRepository.findById(shiftId)).thenReturn(Optional.of(normalShift));
        when(shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId)).thenReturn(List.of(normalShift));

        assertThatThrownBy(() -> shiftService.caregiverCancelShift(
                        caregiverJwt, shiftId, new CaregiverCancelShiftRequest("Ốm đột xuất", true)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("CANCELLATION_EVIDENCE_REQUIRED");

        ShiftResponse cancelled = shiftService.caregiverCancelShift(
                caregiverJwt,
                shiftId,
                new CaregiverCancelShiftRequest("Ốm đột xuất", true, "caregivers/cg/evidence.pdf"));
        assertThat(cancelled.status()).isEqualTo("REPLACED");
        assertThat(cancelled.caregiverId()).isNull();
        assertThat(normalShift.getBackupCaregiverId()).isNull();
        verify(outbox)
                .record(
                        eq("Shift"),
                        eq(shiftId),
                        eq("shift.caregiver-cancelled"),
                        org.mockito.ArgumentMatchers.argThat(payload ->
                                payload instanceof vn.homecare.booking.event.ShiftCaregiverCancelledEvent event
                                        && backup.equals(event.backupCaregiverId())));
    }

    @Test
    @DisplayName("US-05-006: tham gia waitlist trả 3 gợi ý khung giờ và nới tiêu chí")
    void waitlistReturnsAlternativeWindows() {
        when(bookingContextService.requireAccessibleCareContext(customerJwt, recipientId))
                .thenReturn(new vn.homecare.booking.client.CareContextView(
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
                        java.util.Map.of(),
                        List.of()));
        when(bookingContextService.requireServiceRequirements(serviceId))
                .thenReturn(new ServiceRequirementView(
                        serviceId, "CARE", "ELDERLY", false, false, "CAREGIVER", "C1", 2, 1, List.of()));
        when(waitlistEntryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        WaitlistEntryResponse res = waitlistService.joinWaitlist(
                customerJwt,
                new JoinWaitlistRequest(
                        recipientId,
                        serviceId,
                        NOW.plus(5, ChronoUnit.HOURS),
                        NOW.plus(8, ChronoUnit.HOURS),
                        "21550",
                        true,
                        true,
                        "Ưu tiên buổi chiều"));

        assertThat(res.status()).isEqualTo("WAITING");
        assertThat(res.suggestedWindows()).hasSize(3);
        assertThat(res.relaxCriteriaSuggestions()).isNotEmpty();
        verify(outbox).record(eq("WaitlistEntry"), eq(res.id()), eq("waitlist.joined"), any());
    }

    @Test
    @DisplayName("US-07-007: tạo & đọc .ics chỉ chứa mã ca + phường (không PII), thu hồi → TOKEN_REVOKED")
    void calendarFeedRendersWithoutPiiAndChecksRevocation() {
        when(tokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CalendarFeedTokenResponse created = calendarFeedService.createOrRotateToken(caregiverJwt);
        String rawToken =
                created.feedPath().replace("/api/v1/calendar-feeds/", "").replace(".ics", "");
        String hash = CalendarFeedServiceImpl.sha256Hex(rawToken);
        CalendarFeedToken stored = new CalendarFeedToken(created.id(), caregiverId, hash);

        Booking booking = confirmedBooking(BookingType.ONE_TIME, 300_000L);
        Shift shift = assignedShift(NOW.plus(6, ChronoUnit.HOURS), NOW.plus(9, ChronoUnit.HOURS), 300_000L);
        when(tokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(stored));
        when(shiftRepository.searchCaregiverShifts(eq(caregiverId), any(), any(), eq(false), any()))
                .thenReturn(List.of(shift));
        when(bookingRepository.findAllById(any())).thenReturn(List.of(booking));

        String ics = calendarFeedService.renderIcsFeed(rawToken);
        assertThat(ics).contains("BEGIN:VCALENDAR", "SUMMARY:HomeCare SH-000011 (ONE_TIME)", "LOCATION:Phuong 21550");
        assertThat(ics).doesNotContain("Bà Lan", "Nhà riêng");

        stored.revoke(NOW);
        assertThatThrownBy(() -> calendarFeedService.renderIcsFeed(rawToken))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo("TOKEN_REVOKED");
    }

    private Booking confirmedBooking(BookingType type, long totalVnd) {
        Booking b = new Booking(
                bookingId,
                "BK-000011",
                customerId,
                recipientId,
                serviceId,
                type,
                2,
                UUID.randomUUID(),
                "[]",
                totalVnd,
                null,
                "21550",
                "Nhà riêng - 12 Nguyễn Tất Thành",
                null,
                BookingChannel.WEB,
                caregiverId,
                false,
                null,
                customerId);
        b.transitionTo(BookingStatus.CONFIRMED, customerId);
        return b;
    }

    private Shift assignedShift(Instant start, Instant end, long priceVnd) {
        Shift s = new Shift(shiftId, bookingId, "SH-000011", start, end, priceVnd, null, customerId);
        s.assignCaregiver(caregiverId, null, customerId);
        return s;
    }

    private static Jwt jwt(UUID accountId, String role) {
        return Jwt.withTokenValue("tok-" + role)
                .header("alg", "none")
                .subject("sub-" + role)
                .claim("accountId", accountId.toString())
                .claim("roles", List.of(role))
                .build();
    }
}
