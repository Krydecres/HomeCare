package vn.homecare.booking.service.impl;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.booking.dto.request.JoinWaitlistRequest;
import vn.homecare.booking.dto.request.RelaxedSearchRequest;
import vn.homecare.booking.dto.response.AlternativeSlotResponse;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.NoMatchOptionsResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;
import vn.homecare.booking.dto.response.WaitlistEntryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingStatusHistory;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;
import vn.homecare.booking.event.BookingConfirmedEvent;
import vn.homecare.booking.event.BookingRescheduledEvent;
import vn.homecare.booking.mapper.BookingMapper;
import vn.homecare.booking.mapper.ShiftMapper;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.BookingStatusHistoryRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.DispatchAvailabilityService;
import vn.homecare.booking.service.NoMatchService;
import vn.homecare.booking.service.WaitlistService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;

/** Handles no-match alternative slots, soft criteria relaxation, and per-booking waitlist creation (API-SV08-021..023). */
@Service
public class NoMatchServiceImpl implements NoMatchService {

    private static final String DISPATCH_HOTLINE = "1900-636-890";
    private static final List<Long> ALTERNATIVE_HOUR_OFFSETS = List.of(2L, 4L, 24L);

    private final BookingRepository bookingRepository;
    private final ShiftRepository shiftRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final WaitlistService waitlistService;
    private final DispatchAvailabilityService dispatchAvailabilityService;
    private final BookingMapper bookingMapper;
    private final ShiftMapper shiftMapper;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public NoMatchServiceImpl(
            BookingRepository bookingRepository,
            ShiftRepository shiftRepository,
            BookingStatusHistoryRepository historyRepository,
            WaitlistService waitlistService,
            DispatchAvailabilityService dispatchAvailabilityService,
            BookingMapper bookingMapper,
            ShiftMapper shiftMapper,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            Clock clock) {
        this.bookingRepository = bookingRepository;
        this.shiftRepository = shiftRepository;
        this.historyRepository = historyRepository;
        this.waitlistService = waitlistService;
        this.dispatchAvailabilityService = dispatchAvailabilityService;
        this.bookingMapper = bookingMapper;
        this.shiftMapper = shiftMapper;
        this.outbox = outbox;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public NoMatchOptionsResponse getNoMatchOptions(Jwt jwt, UUID bookingId) {
        Booking booking = requireAccessibleBooking(jwt, bookingId);
        List<Shift> shifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId);
        Shift missedShift = shifts.stream()
                .filter(s -> "NO_MATCH".equals(s.getCancelReason()))
                .findFirst()
                .orElse(shifts.isEmpty() ? null : shifts.getFirst());
        Instant now = Instant.now(clock);
        List<AlternativeSlotResponse> alternatives = missedShift == null
                ? List.of()
                : ALTERNATIVE_HOUR_OFFSETS.stream()
                        .filter(hours -> missedShift
                                .getStartAt()
                                .plus(hours, ChronoUnit.HOURS)
                                .isAfter(now))
                        .map(hours -> {
                            Instant from = missedShift.getStartAt().plus(hours, ChronoUnit.HOURS);
                            Instant to = missedShift.getEndAt().plus(hours, ChronoUnit.HOURS);
                            int count = dispatchAvailabilityService.availableCount(missedShift.getId(), from, to);
                            return buildAlternative(
                                    bookingId, missedShift.getStartAt(), missedShift.getEndAt(), hours, count);
                        })
                        .filter(slot -> slot.availableCount() > 0)
                        .toList();
        boolean canJoinWaitlist =
                booking.getStatus() != BookingStatus.CANCELLED && booking.getStatus() != BookingStatus.COMPLETED;
        String hint = "Khu vực " + booking.getWardCode() + " · Có thể chọn giờ thay thế hoặc nới tiêu chí tìm kiếm";
        return new NoMatchOptionsResponse(alternatives, canJoinWaitlist, DISPATCH_HOTLINE, hint);
    }

    @Override
    @Transactional
    public BookingResponse selectAlternativeSlot(Jwt jwt, UUID bookingId, UUID slotId) {
        Booking booking = requireAccessibleBooking(jwt, bookingId);
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "BOOKING_NOT_RESCHEDULABLE",
                    "Đơn đã hủy hoặc hoàn thành, không thể chọn khung giờ thay thế.");
        }
        List<Shift> shifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId);
        Shift primary = shifts.stream()
                .filter(s -> s.getStatus() != ShiftStatus.CANCELLED && s.getStatus() != ShiftStatus.COMPLETED)
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT, "NO_ACTIVE_SHIFT", "Không tìm thấy ca phù hợp để đổi giờ."));

        long offsetHours = ALTERNATIVE_HOUR_OFFSETS.stream()
                .filter(hours -> slotUuid(bookingId, hours).equals(slotId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "ALTERNATIVE_SLOT_NOT_FOUND",
                        "Khung giờ thay thế không hợp lệ hoặc đã hết hạn."));

        Instant oldStart = primary.getStartAt();
        Instant oldEnd = primary.getEndAt();
        Instant newStart = oldStart.plus(offsetHours, ChronoUnit.HOURS);
        Instant newEnd = oldEnd.plus(offsetHours, ChronoUnit.HOURS);
        if (dispatchAvailabilityService.availableCount(primary.getId(), newStart, newEnd) == 0) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "ALTERNATIVE_SLOT_UNAVAILABLE",
                    "Khung giờ này hiện không còn nhân viên phù hợp.");
        }
        UUID actorId = BookingActor.accountId(jwt);
        Instant now = Instant.now(clock);
        primary.reschedule(newStart, newEnd, primary.getPriceVnd(), null, null, actorId);
        shiftRepository.save(primary);

        String fromStatus = booking.getStatus().name();
        if (booking.getStatus() == BookingStatus.NO_MATCH) {
            booking.transitionTo(BookingStatus.SEARCHING, actorId);
            bookingRepository.save(booking);
        }

        historyRepository.save(new BookingStatusHistory(
                UuidV7.next(now),
                booking.getId(),
                primary.getId(),
                fromStatus,
                booking.getStatus().name(),
                actorId,
                "Customer selected alternative time slot"));

        outbox.record(
                "Booking",
                booking.getId(),
                "booking.rescheduled",
                new BookingRescheduledEvent(
                        booking.getId(),
                        primary.getId(),
                        booking.getCustomerId(),
                        null,
                        booking.getWardCode(),
                        booking.getCareServiceId(),
                        oldStart,
                        oldEnd,
                        newStart,
                        newEnd,
                        0L,
                        false,
                        "Customer selected alternative time slot"));

        if (booking.getStatus() == BookingStatus.SEARCHING) {
            outbox.record("Booking", booking.getId(), "booking.confirmed", buildConfirmedEvent(booking, shifts));
        }

        audit.record("SELECT_ALTERNATIVE_SLOT", "Booking", booking.getId(), "offsetHours=" + offsetHours);
        List<ShiftSummaryResponse> shiftSummaries =
                shifts.stream().map(s -> shiftMapper.toSummary(s, booking)).toList();
        return bookingMapper.toResponse(booking, shiftSummaries);
    }

    @Override
    @Transactional
    public BookingResponse triggerRelaxedSearch(Jwt jwt, UUID bookingId, RelaxedSearchRequest request) {
        Booking booking = requireAccessibleBooking(jwt, bookingId);
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "BOOKING_NOT_ELIGIBLE",
                    "Đơn đã kết thúc, không thể tìm lại nhân viên.");
        }
        boolean relaxGender = request != null && Boolean.TRUE.equals(request.relaxGenderPreference());
        boolean acceptNew = request != null && Boolean.TRUE.equals(request.acceptNewCaregivers());
        if (!relaxGender && !acceptNew) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "RELAXED_FILTER_REQUIRED",
                    "Vui lòng chọn ít nhất một tiêu chí nới lỏng để tìm lại.");
        }

        UUID actorId = BookingActor.accountId(jwt);
        Instant now = Instant.now(clock);
        String prevStatus = booking.getStatus().name();
        if (booking.getStatus() == BookingStatus.NO_MATCH) {
            booking.transitionTo(BookingStatus.SEARCHING, actorId);
            bookingRepository.save(booking);
        }

        List<Shift> shifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId);
        String note = "Relaxed soft search: relaxGender=" + relaxGender + ", acceptNew=" + acceptNew;
        historyRepository.save(new BookingStatusHistory(
                UuidV7.next(now),
                booking.getId(),
                null,
                prevStatus,
                booking.getStatus().name(),
                actorId,
                note));

        outbox.record(
                "Booking",
                booking.getId(),
                "booking.relaxed-search",
                Map.of(
                        "bookingId", booking.getId(),
                        "customerAccountId", booking.getCustomerId(),
                        "wardCode", booking.getWardCode(),
                        "careServiceId", booking.getCareServiceId(),
                        "relaxGenderPreference", relaxGender,
                        "acceptNewCaregivers", acceptNew));

        if (booking.getStatus() == BookingStatus.SEARCHING) {
            outbox.record("Booking", booking.getId(), "booking.confirmed", buildConfirmedEvent(booking, shifts));
        }

        audit.record("TRIGGER_RELAXED_SEARCH", "Booking", booking.getId(), note);
        List<ShiftSummaryResponse> shiftSummaries =
                shifts.stream().map(s -> shiftMapper.toSummary(s, booking)).toList();
        return bookingMapper.toResponse(booking, shiftSummaries);
    }

    private BookingConfirmedEvent buildConfirmedEvent(Booking booking, List<Shift> shifts) {
        Instant startTime =
                shifts.isEmpty() ? Instant.now(clock) : shifts.getFirst().getStartAt();
        List<BookingConfirmedEvent.ConfirmedShiftPayload> payloads = shifts.stream()
                .map(s -> new BookingConfirmedEvent.ConfirmedShiftPayload(
                        s.getId(), s.getShiftCode(), s.getStartAt(), s.getEndAt(), s.getPriceVnd()))
                .toList();
        return new BookingConfirmedEvent(
                booking.getId(),
                booking.getBookingCode(),
                booking.getCustomerId(),
                booking.getCareRecipientId(),
                booking.getCareServiceId(),
                booking.getBookingType().name(),
                booking.getWardCode(),
                startTime,
                shifts.size(),
                booking.getSelectedCaregiverId(),
                booking.isAcceptBackupCaregiver(),
                payloads);
    }

    @Override
    @Transactional
    public WaitlistEntryResponse joinBookingWaitlist(Jwt jwt, UUID bookingId) {
        Booking booking = requireAccessibleBooking(jwt, bookingId);
        List<Shift> shifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId);
        Instant now = Instant.now(clock);
        Instant desiredFrom = shifts.isEmpty()
                ? now.plus(4, ChronoUnit.HOURS)
                : shifts.getFirst().getStartAt();
        Instant desiredTo = shifts.isEmpty()
                ? desiredFrom.plus(Duration.ofHours(4))
                : shifts.getFirst().getEndAt();
        return waitlistService.joinWaitlist(
                jwt,
                new JoinWaitlistRequest(
                        booking.getCareRecipientId(),
                        booking.getCareServiceId(),
                        desiredFrom,
                        desiredTo,
                        booking.getWardCode(),
                        true,
                        true,
                        "Waitlist from booking " + booking.getBookingCode()));
    }

    private Booking requireAccessibleBooking(Jwt jwt, UUID bookingId) {
        Booking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow(
                        () -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy đơn."));
        if (!BookingActor.hasRole(jwt, "DISPATCHER") && !BookingActor.hasRole(jwt, "ADMIN")) {
            UUID actorId = BookingActor.accountId(jwt);
            if (!booking.getCustomerId().equals(actorId)) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền thao tác trên đơn này.");
            }
        }
        return booking;
    }

    private static AlternativeSlotResponse buildAlternative(
            UUID bookingId, Instant baseStart, Instant baseEnd, long offsetHours, int availableCount) {
        return new AlternativeSlotResponse(
                slotUuid(bookingId, offsetHours),
                baseStart.plus(offsetHours, ChronoUnit.HOURS),
                baseEnd.plus(offsetHours, ChronoUnit.HOURS),
                availableCount);
    }

    public static UUID slotUuid(UUID bookingId, long offsetHours) {
        return UUID.nameUUIDFromBytes((bookingId + ":ALT:" + offsetHours).getBytes(StandardCharsets.UTF_8));
    }
}
