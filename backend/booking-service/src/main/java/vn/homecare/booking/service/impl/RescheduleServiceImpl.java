package vn.homecare.booking.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.booking.client.PriceQuoteQuery;
import vn.homecare.booking.client.PriceQuoteView;
import vn.homecare.booking.client.ServiceRequirementView;
import vn.homecare.booking.config.BookingProperties;
import vn.homecare.booking.dto.request.RescheduleBookingRequest;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingStatusHistory;
import vn.homecare.booking.entity.RecurrenceRule;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;
import vn.homecare.booking.event.BookingRescheduledEvent;
import vn.homecare.booking.mapper.BookingMapper;
import vn.homecare.booking.mapper.ShiftMapper;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.BookingStatusHistoryRepository;
import vn.homecare.booking.repository.RecurrenceRuleRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.booking.service.RescheduleService;
import vn.homecare.booking.service.SlotHoldService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;

/**
 * Free shift rescheduling service (> 24h before shift start, max once per shift; US-05-009, API-SV08-006).
 */
@Service
public class RescheduleServiceImpl implements RescheduleService {

    private static final Set<ShiftStatus> INACTIVE_SHIFT_STATUSES =
            Set.of(ShiftStatus.CANCELLED, ShiftStatus.COMPLETED, ShiftStatus.NO_SHOW, ShiftStatus.REPLACED);

    private final BookingRepository bookingRepository;
    private final ShiftRepository shiftRepository;
    private final RecurrenceRuleRepository recurrenceRuleRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final BookingContextService bookingContextService;
    private final SlotHoldService slotHoldService;
    private final BookingMapper bookingMapper;
    private final ShiftMapper shiftMapper;
    private final BookingProperties properties;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public RescheduleServiceImpl(
            BookingRepository bookingRepository,
            ShiftRepository shiftRepository,
            RecurrenceRuleRepository recurrenceRuleRepository,
            BookingStatusHistoryRepository historyRepository,
            BookingContextService bookingContextService,
            SlotHoldService slotHoldService,
            BookingMapper bookingMapper,
            ShiftMapper shiftMapper,
            BookingProperties properties,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            Clock clock) {
        this.bookingRepository = bookingRepository;
        this.shiftRepository = shiftRepository;
        this.recurrenceRuleRepository = recurrenceRuleRepository;
        this.historyRepository = historyRepository;
        this.bookingContextService = bookingContextService;
        this.slotHoldService = slotHoldService;
        this.bookingMapper = bookingMapper;
        this.shiftMapper = shiftMapper;
        this.properties = properties;
        this.outbox = outbox;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional
    public BookingResponse reschedule(Jwt jwt, UUID bookingId, RescheduleBookingRequest request) {
        Booking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow(
                        () -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy đơn."));
        UUID actorId = BookingActor.accountId(jwt);
        boolean isDispatcher = BookingActor.hasRole(jwt, "DISPATCHER") || BookingActor.hasRole(jwt, "ADMIN");
        if (!isDispatcher && !booking.getCustomerId().equals(actorId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền dời lịch đơn này.");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "INVALID_BOOKING_STATE", "Không thể dời lịch đơn đã kết thúc.");
        }

        List<Shift> shifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId);
        Shift target = resolveShift(shifts, request.shiftId());
        if (target.getStatus() == ShiftStatus.CHECKED_IN
                || target.getStatus() == ShiftStatus.CHECKED_OUT
                || target.getStatus() == ShiftStatus.EN_ROUTE
                || INACTIVE_SHIFT_STATUSES.contains(target.getStatus())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "RESCHEDULE_TOO_LATE",
                    "Không thể dời ca đang thực hiện hoặc đã kết thúc.");
        }

        Instant now = Instant.now(clock);
        if (target.getRescheduleCount() >= 1) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "RESCHEDULE_TOO_LATE",
                    "Mỗi ca chỉ được dời miễn phí tối đa 1 lần; vui lòng hủy và đặt mới.");
        }
        if (Duration.between(now, target.getStartAt()).toHours() <= 24) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "RESCHEDULE_TOO_LATE",
                    "Chỉ được dời lịch miễn phí khi còn trên 24 giờ trước giờ bắt đầu.");
        }

        validateNewWindow(now, request.newStartAt(), request.newEndAt());

        if (shiftRepository.existsOverlappingRecipientShiftExcludingShift(
                booking.getCareRecipientId(),
                target.getId(),
                request.newStartAt(),
                request.newEndAt(),
                INACTIVE_SHIFT_STATUSES)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "SLOT_CONFLICT", "Người được chăm sóc đã có ca khác trùng khung giờ mới.");
        }

        UUID prevCaregiverId = target.getCaregiverId();
        UUID retainedCaregiverId = null;
        Instant newHoldExpiresAt = null;
        if (request.keepSameCaregiverOrDefault() && prevCaregiverId != null) {
            Instant bufferedStart = request.newStartAt().minus(properties.travelBufferMinutes(), ChronoUnit.MINUTES);
            Instant bufferedEnd = request.newEndAt().plus(properties.travelBufferMinutes(), ChronoUnit.MINUTES);
            boolean conflict = shiftRepository.existsCaregiverConflictExcludingShift(
                    prevCaregiverId, target.getId(), bufferedStart, bufferedEnd, INACTIVE_SHIFT_STATUSES, now);
            if (!conflict
                    && slotHoldService.acquireHold(
                            prevCaregiverId, request.newStartAt(), request.newEndAt(), bookingId)) {
                retainedCaregiverId = prevCaregiverId;
                newHoldExpiresAt = now.plus(properties.slotHoldTtl());
            }
        }

        ServiceRequirementView req = bookingContextService.requireServiceRequirements(booking.getCareServiceId());
        int hours = (int) Math.ceil(
                Duration.between(request.newStartAt(), request.newEndAt()).toMinutes() / 60.0);
        PriceQuoteView newQuote = bookingContextService.calculatePriceQuote(new PriceQuoteQuery(
                booking.getCareServiceId(),
                "HOUR",
                Math.max(1, hours),
                null,
                booking.getWardCode(),
                request.newStartAt(),
                Math.max(1, req.requiredStaffCount()),
                booking.getPromotionCode(),
                booking.getCustomerId()));

        long oldPrice = target.getPriceVnd();
        long newPrice = newQuote.totalAmountVnd();
        long priceDelta = newPrice - oldPrice;
        Instant prevStart = target.getStartAt();
        Instant prevEnd = target.getEndAt();

        target.reschedule(
                request.newStartAt(), request.newEndAt(), newPrice, retainedCaregiverId, newHoldExpiresAt, actorId);
        shiftRepository.save(target);

        if (retainedCaregiverId == null && booking.getStatus() == BookingStatus.CONFIRMED) {
            boolean anyAssigned = shifts.stream().anyMatch(s -> s.getCaregiverId() != null);
            if (!anyAssigned) {
                booking.transitionTo(BookingStatus.SEARCHING, actorId);
            }
        }
        booking.adjustTotalVnd(Math.max(0L, booking.getTotalVnd() + priceDelta), actorId);
        bookingRepository.save(booking);

        String reasonText = request.reason() != null && !request.reason().isBlank()
                ? request.reason()
                : "Rescheduled shift " + target.getShiftCode();
        historyRepository.save(new BookingStatusHistory(
                UuidV7.next(now),
                bookingId,
                target.getId(),
                target.getStatus().name(),
                target.getStatus().name(),
                actorId,
                reasonText));

        outbox.record(
                "Booking",
                bookingId,
                "booking.rescheduled",
                new BookingRescheduledEvent(
                        bookingId,
                        target.getId(),
                        booking.getCustomerId(),
                        retainedCaregiverId,
                        booking.getWardCode(),
                        booking.getCareServiceId(),
                        prevStart,
                        prevEnd,
                        request.newStartAt(),
                        request.newEndAt(),
                        priceDelta,
                        retainedCaregiverId != null,
                        reasonText));
        audit.record("BOOKING_RESCHEDULED", "Booking", bookingId, null);

        List<ShiftSummaryResponse> shiftSummaries =
                shifts.stream().map(s -> shiftMapper.toSummary(s, booking)).toList();
        RecurrenceRule rule =
                recurrenceRuleRepository.findByBookingId(bookingId).orElse(null);
        return bookingMapper.toResponse(
                booking,
                shiftSummaries,
                rule != null ? rule.getRrule() : null,
                rule != null ? rule.getUntilDate() : null,
                null);
    }

    private Shift resolveShift(List<Shift> shifts, UUID shiftId) {
        if (shiftId != null) {
            return shifts.stream()
                    .filter(s -> s.getId().equals(shiftId))
                    .findFirst()
                    .orElseThrow(
                            () -> new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca."));
        }
        return shifts.stream()
                .filter(s -> !INACTIVE_SHIFT_STATUSES.contains(s.getStatus()))
                .findFirst()
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Đơn không có ca hoạt động."));
    }

    private void validateNewWindow(Instant now, Instant newStartAt, Instant newEndAt) {
        if (!newEndAt.isAfter(newStartAt)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "Thời gian kết thúc mới phải sau bắt đầu.");
        }
        long minutes = Duration.between(newStartAt, newEndAt).toMinutes();
        if (minutes > properties.maxShiftHours() * 60L) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SHIFT_DURATION_EXCEEDED",
                    "Mỗi ca chăm sóc tối đa " + properties.maxShiftHours() + " giờ.");
        }
        if (newStartAt.isBefore(now.plus(properties.minLeadTimeHours(), ChronoUnit.HOURS))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "LEAD_TIME_TOO_SHORT",
                    "Khung giờ mới phải cách hiện tại tối thiểu " + properties.minLeadTimeHours() + " giờ.");
        }
        if (newStartAt.isAfter(now.plus(properties.maxAdvanceDays(), ChronoUnit.DAYS))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "BOOKING_TOO_FAR_AHEAD",
                    "Chỉ được dời lịch trong vòng " + properties.maxAdvanceDays() + " ngày.");
        }
    }
}
