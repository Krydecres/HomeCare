package vn.homecare.booking.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.booking.dto.request.CancelBookingRequest;
import vn.homecare.booking.dto.response.CancellationResultResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingStatusHistory;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;
import vn.homecare.booking.event.BookingCancelledEvent;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.BookingStatusHistoryRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.CancellationService;
import vn.homecare.booking.service.SlotHoldService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;

/**
 * Policy-based booking/shift cancellation and refund split calculation (US-05-008, US-05-016, OQ-008).
 */
@Service
public class CancellationServiceImpl implements CancellationService {

    private static final Set<ShiftStatus> NON_CANCELLABLE_SHIFT_STATUSES =
            Set.of(ShiftStatus.CHECKED_IN, ShiftStatus.CHECKED_OUT, ShiftStatus.COMPLETED);
    private static final Set<ShiftStatus> INACTIVE_SHIFT_STATUSES =
            Set.of(ShiftStatus.CANCELLED, ShiftStatus.COMPLETED, ShiftStatus.NO_SHOW, ShiftStatus.REPLACED);

    private final BookingRepository bookingRepository;
    private final ShiftRepository shiftRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final SlotHoldService slotHoldService;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public CancellationServiceImpl(
            BookingRepository bookingRepository,
            ShiftRepository shiftRepository,
            BookingStatusHistoryRepository historyRepository,
            SlotHoldService slotHoldService,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            Clock clock) {
        this.bookingRepository = bookingRepository;
        this.shiftRepository = shiftRepository;
        this.historyRepository = historyRepository;
        this.slotHoldService = slotHoldService;
        this.outbox = outbox;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional
    public CancellationResultResponse cancelBooking(Jwt jwt, UUID bookingId, CancelBookingRequest request) {
        Booking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow(
                        () -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy đơn."));
        UUID actorId = BookingActor.accountId(jwt);
        boolean isDispatcher = BookingActor.hasRole(jwt, "DISPATCHER") || BookingActor.hasRole(jwt, "ADMIN");
        if (!isDispatcher && !booking.getCustomerId().equals(actorId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền hủy đơn này.");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "INVALID_BOOKING_STATE",
                    "Đơn đã hoàn thành hoặc đã hủy trước đó.");
        }

        List<Shift> allShifts = shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId);
        List<Shift> targetShifts = resolveTargetShifts(allShifts, bookingId, request.shiftId());

        if (targetShifts.stream().anyMatch(s -> NON_CANCELLABLE_SHIFT_STATUSES.contains(s.getStatus()))) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "ALREADY_STARTED",
                    "Không thể hủy ca đang thực hiện hoặc đã hoàn thành.");
        }

        Instant now = Instant.now(clock);
        long grossVnd = targetShifts.stream().mapToLong(Shift::getPriceVnd).sum();
        FeeBreakdown fee = calculateFee(now, booking, targetShifts, grossVnd, request.reasonCategory());

        if (request.isPreviewOnly()) {
            return new CancellationResultResponse(
                    bookingId,
                    request.shiftId(),
                    booking.getStatus().name(),
                    fee.refundVnd(),
                    fee.totalFeeVnd(),
                    fee.caregiverCompVnd(),
                    fee.platformFeeVnd(),
                    fee.refundPercent(),
                    fee.formulaReason(),
                    true,
                    null);
        }

        String actorRole = isDispatcher ? "DISPATCHER" : "CUSTOMER";
        List<UUID> cancelledShiftIds = new ArrayList<>();
        List<UUID> affectedCaregivers = new ArrayList<>();

        for (Shift shift : targetShifts) {
            String prevStatus = shift.getStatus().name();
            if (shift.getCaregiverId() != null && !affectedCaregivers.contains(shift.getCaregiverId())) {
                affectedCaregivers.add(shift.getCaregiverId());
            }
            shift.cancel(actorRole, request.reason(), actorId);
            shiftRepository.save(shift);
            slotHoldService.releaseHold(booking.getSelectedCaregiverId(), shift.getStartAt(), shift.getEndAt());
            cancelledShiftIds.add(shift.getId());
            historyRepository.save(new BookingStatusHistory(
                    UuidV7.next(now),
                    bookingId,
                    shift.getId(),
                    prevStatus,
                    ShiftStatus.CANCELLED.name(),
                    actorId,
                    request.reason()));
        }

        boolean allRemainingInactive = allShifts.stream()
                .allMatch(
                        s -> cancelledShiftIds.contains(s.getId()) || INACTIVE_SHIFT_STATUSES.contains(s.getStatus()));
        String bookingPrevStatus = booking.getStatus().name();
        if (allRemainingInactive) {
            boolean anyCompleted = allShifts.stream().anyMatch(s -> s.getStatus() == ShiftStatus.COMPLETED);
            BookingStatus nextBookingStatus = anyCompleted ? BookingStatus.COMPLETED : BookingStatus.CANCELLED;
            booking.transitionTo(nextBookingStatus, actorId);
            historyRepository.save(new BookingStatusHistory(
                    UuidV7.next(now),
                    bookingId,
                    null,
                    bookingPrevStatus,
                    nextBookingStatus.name(),
                    actorId,
                    request.reason()));
        }
        booking.adjustTotalVnd(Math.max(0L, booking.getTotalVnd() - grossVnd), actorId);
        bookingRepository.save(booking);

        Instant earliestStart = targetShifts.stream()
                .map(Shift::getStartAt)
                .min(Comparator.naturalOrder())
                .orElse(now);
        outbox.record(
                "Booking",
                bookingId,
                "booking.cancelled",
                new BookingCancelledEvent(
                        bookingId,
                        booking.getBookingCode(),
                        booking.getCustomerId(),
                        booking.getCareRecipientId(),
                        booking.getCareServiceId(),
                        booking.getWardCode(),
                        earliestStart,
                        cancelledShiftIds.size(),
                        request.reason(),
                        actorRole,
                        fee.refundVnd(),
                        fee.totalFeeVnd(),
                        booking.getPolicyVersion(),
                        cancelledShiftIds,
                        fee.caregiverCompVnd(),
                        affectedCaregivers));
        audit.record("BOOKING_CANCELLED", "Booking", bookingId, null);

        return new CancellationResultResponse(
                bookingId,
                request.shiftId(),
                booking.getStatus().name(),
                fee.refundVnd(),
                fee.totalFeeVnd(),
                fee.caregiverCompVnd(),
                fee.platformFeeVnd(),
                fee.refundPercent(),
                fee.formulaReason(),
                false,
                now);
    }

    private List<Shift> resolveTargetShifts(List<Shift> allShifts, UUID bookingId, UUID shiftId) {
        if (shiftId != null) {
            Shift matched = allShifts.stream()
                    .filter(s -> s.getId().equals(shiftId))
                    .findFirst()
                    .orElseThrow(
                            () -> new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca."));
            if (INACTIVE_SHIFT_STATUSES.contains(matched.getStatus())) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "ALREADY_STARTED",
                        "Ca này đã kết thúc hoặc đã bị hủy trước đó.");
            }
            return List.of(matched);
        }
        List<Shift> cancellable = allShifts.stream()
                .filter(s -> s.getStatus() != ShiftStatus.CANCELLED && s.getStatus() != ShiftStatus.REPLACED)
                .filter(s -> s.getStatus() != ShiftStatus.COMPLETED)
                .toList();
        if (cancellable.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "ALREADY_STARTED", "Đơn không còn ca nào có thể hủy.");
        }
        return cancellable;
    }

    private FeeBreakdown calculateFee(
            Instant now, Booking booking, List<Shift> targets, long grossVnd, String reasonCategory) {
        if (booking.getStatus() == BookingStatus.PENDING_PAYMENT || booking.getStatus() == BookingStatus.NO_MATCH) {
            return new FeeBreakdown(grossVnd, 0L, 0L, 0L, 100, "Hủy khi chưa thanh toán / chưa ghép: hoàn 100%");
        }
        boolean waivedMedical = "HOSPITALIZED_OR_DECEASED".equalsIgnoreCase(reasonCategory)
                || (booking.getBookingType() == BookingType.HOSPITAL_SITTING
                        && "EARLY_HOSPITAL_DISCHARGE".equalsIgnoreCase(reasonCategory));
        if (waivedMedical) {
            return new FeeBreakdown(grossVnd, 0L, 0L, 0L, 100, "Miễn phí hủy do nhập viện/xuất viện sớm");
        }

        Instant earliest = targets.stream()
                .map(Shift::getStartAt)
                .min(Comparator.naturalOrder())
                .orElse(now);
        boolean anyEnRoute = targets.stream().anyMatch(s -> s.getStatus() == ShiftStatus.EN_ROUTE);
        boolean hasAssignedCaregiver = targets.stream().anyMatch(s -> Objects.nonNull(s.getCaregiverId()));
        long hoursBefore = Duration.between(now, earliest).toHours();

        if (!anyEnRoute && hoursBefore >= 24) {
            return new FeeBreakdown(
                    grossVnd,
                    0L,
                    0L,
                    0L,
                    100,
                    "Hủy trước > 24h (policyVersion " + booking.getPolicyVersion() + "): hoàn 100%");
        }
        if (!anyEnRoute && hoursBefore >= 4) {
            long fee = Math.round(grossVnd * 0.30);
            long caregiverComp = hasAssignedCaregiver ? Math.round(grossVnd * 0.20) : 0L;
            long platformFee = fee - caregiverComp;
            return new FeeBreakdown(
                    grossVnd - fee,
                    fee,
                    caregiverComp,
                    platformFee,
                    70,
                    "Hủy trước 4–24h (policyVersion " + booking.getPolicyVersion() + "): hoàn 70%, phí 30%");
        }
        long fee = Math.round(grossVnd * 0.50);
        long caregiverComp = hasAssignedCaregiver ? Math.round(grossVnd * 0.35) : 0L;
        long platformFee = fee - caregiverComp;
        return new FeeBreakdown(
                grossVnd - fee,
                fee,
                caregiverComp,
                platformFee,
                50,
                "Hủy < 4h hoặc nhân viên đang tới (policyVersion " + booking.getPolicyVersion()
                        + "): hoàn 50%, phí 50%");
    }

    private record FeeBreakdown(
            long refundVnd,
            long totalFeeVnd,
            long caregiverCompVnd,
            long platformFeeVnd,
            int refundPercent,
            String formulaReason) {}
}
