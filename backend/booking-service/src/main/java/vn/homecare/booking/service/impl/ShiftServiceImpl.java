package vn.homecare.booking.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.booking.client.PriceQuoteQuery;
import vn.homecare.booking.client.PriceQuoteView;
import vn.homecare.booking.client.ServiceRequirementView;
import vn.homecare.booking.config.BookingProperties;
import vn.homecare.booking.dto.request.CaregiverCancelShiftRequest;
import vn.homecare.booking.dto.request.ExtendShiftRequest;
import vn.homecare.booking.dto.request.ShiftSearchRequest;
import vn.homecare.booking.dto.response.InternalShiftResponse;
import vn.homecare.booking.dto.response.ShiftDetailResponse;
import vn.homecare.booking.dto.response.ShiftResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingStatusHistory;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;
import vn.homecare.booking.event.ShiftCaregiverCancelledEvent;
import vn.homecare.booking.event.ShiftExtendedEvent;
import vn.homecare.booking.mapper.ShiftMapper;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.BookingStatusHistoryRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.booking.service.ShiftService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;

@Service
public class ShiftServiceImpl implements ShiftService {

    private static final Set<ShiftStatus> INACTIVE_SHIFT_STATUSES =
            Set.of(ShiftStatus.CANCELLED, ShiftStatus.COMPLETED, ShiftStatus.NO_SHOW, ShiftStatus.REPLACED);
    private static final Set<ShiftStatus> CAREGIVER_NON_CANCELLABLE = Set.of(
            ShiftStatus.CHECKED_IN,
            ShiftStatus.CHECKED_OUT,
            ShiftStatus.COMPLETED,
            ShiftStatus.CANCELLED,
            ShiftStatus.NO_SHOW,
            ShiftStatus.REPLACED);

    private final ShiftRepository shiftRepository;
    private final BookingRepository bookingRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final BookingContextService bookingContextService;
    private final ShiftMapper shiftMapper;
    private final BookingProperties properties;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public ShiftServiceImpl(
            ShiftRepository shiftRepository,
            BookingRepository bookingRepository,
            BookingStatusHistoryRepository historyRepository,
            BookingContextService bookingContextService,
            ShiftMapper shiftMapper,
            BookingProperties properties,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            Clock clock) {
        this.shiftRepository = shiftRepository;
        this.bookingRepository = bookingRepository;
        this.historyRepository = historyRepository;
        this.bookingContextService = bookingContextService;
        this.shiftMapper = shiftMapper;
        this.properties = properties;
        this.outbox = outbox;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShiftSummaryResponse> listMyShifts(Jwt jwt, ShiftSearchRequest request) {
        UUID caregiverId = BookingActor.accountId(jwt);
        List<ShiftStatus> statuses = (request != null
                        && request.status() != null
                        && !request.status().isBlank())
                ? List.of(ShiftStatus.valueOf(request.status()))
                : List.of();
        Instant effectiveFrom =
                (request != null && request.from() != null) ? request.from() : Instant.parse("2000-01-01T00:00:00Z");
        Instant effectiveTo =
                (request != null && request.to() != null) ? request.to() : Instant.parse("2100-01-01T00:00:00Z");
        List<Shift> shifts = shiftRepository.searchCaregiverShifts(
                caregiverId, effectiveFrom, effectiveTo, statuses.isEmpty(), statuses);
        if (shifts.isEmpty()) {
            return List.of();
        }
        Map<UUID, Booking> bookings =
                bookingRepository
                        .findAllById(shifts.stream().map(Shift::getBookingId).collect(Collectors.toSet()))
                        .stream()
                        .collect(Collectors.toMap(Booking::getId, Function.identity()));
        return shifts.stream()
                .map(s -> shiftMapper.toSummary(s, bookings.get(s.getBookingId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ShiftDetailResponse getShiftDetail(Jwt jwt, UUID shiftId) {
        Shift shift = findShift(shiftId);
        Booking booking = findBooking(shift.getBookingId());

        boolean isDispatcherOrAdmin = BookingActor.hasRole(jwt, "DISPATCHER") || BookingActor.hasRole(jwt, "ADMIN");
        UUID actorId = BookingActor.accountId(jwt);
        boolean isOwnerCustomer =
                BookingActor.hasRole(jwt, "CUSTOMER") && booking.getCustomerId().equals(actorId);
        boolean isAssignedCaregiver = BookingActor.hasRole(jwt, "CAREGIVER")
                && (shift.isAssignedToAccount(actorId) || shift.isBackupForAccount(actorId));

        if (!isDispatcherOrAdmin && !isOwnerCustomer && !isAssignedCaregiver) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "ACCESS_WINDOW_CLOSED", "Bạn không có quyền xem chi tiết ca này.");
        }

        boolean showFullAddress = isDispatcherOrAdmin || isOwnerCustomer || isAssignedCaregiver;
        String visibleLocation = showFullAddress ? booking.getLocationSnapshot() : "Phường/Xã " + booking.getWardCode();
        String visibleNotes = showFullAddress ? booking.getNotes() : null;
        return shiftMapper.toDetail(shift, booking, visibleLocation, visibleNotes);
    }

    @Override
    @Transactional
    public ShiftResponse extendShift(Jwt jwt, UUID shiftId, ExtendShiftRequest request) {
        if (request.additionalMinutes() % 30 != 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_EXTENSION_STEP", "Thời gian gia hạn phải là bội số 30 phút.");
        }
        if (!request.isCaregiverAccepted()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "CAREGIVER_ACCEPTANCE_REQUIRED",
                    "Cần sự đồng ý của nhân viên trước khi gia hạn ca.");
        }

        Shift shift = findShift(shiftId);
        Booking booking = findBooking(shift.getBookingId());
        UUID actorId = BookingActor.accountId(jwt);
        boolean isDispatcher = BookingActor.hasRole(jwt, "DISPATCHER") || BookingActor.hasRole(jwt, "ADMIN");
        boolean isCustomerOwner = booking.getCustomerId().equals(actorId);
        boolean isAssignedCaregiver = shift.isAssignedToAccount(actorId);
        if (!isDispatcher && !isCustomerOwner && !isAssignedCaregiver) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền gia hạn ca này.");
        }
        if (shift.getStatus() != ShiftStatus.CHECKED_IN) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "INVALID_SHIFT_STATE",
                    "Chỉ được gia hạn ca đang thực hiện (CHECKED_IN).");
        }

        long currentMinutes =
                Duration.between(shift.getStartAt(), shift.getEndAt()).toMinutes();
        long nextTotalMinutes = currentMinutes + request.additionalMinutes();
        if (nextTotalMinutes > properties.maxShiftHours() * 60L) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "EXCEEDS_WORK_LIMIT",
                    "Tổng thời lượng ca sau gia hạn không được vượt quá " + properties.maxShiftHours() + " giờ.");
        }

        Instant now = Instant.now(clock);
        Instant newEndAt = shift.getEndAt().plus(request.additionalMinutes(), ChronoUnit.MINUTES);
        if (shift.getCaregiverId() != null) {
            Instant bufferedStart = shift.getEndAt();
            Instant bufferedEnd = newEndAt.plus(properties.travelBufferMinutes(), ChronoUnit.MINUTES);
            if (shiftRepository.existsCaregiverConflictExcludingShift(
                    shift.getCaregiverId(), shiftId, bufferedStart, bufferedEnd, INACTIVE_SHIFT_STATUSES, now)) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "EXCEEDS_WORK_LIMIT",
                        "Nhân viên đã có ca tiếp theo trùng với thời gian gia hạn.");
            }
        }

        ServiceRequirementView req = bookingContextService.requireServiceRequirements(booking.getCareServiceId());
        PriceQuoteView hourlyQuote = bookingContextService.calculatePriceQuote(new PriceQuoteQuery(
                booking.getCareServiceId(),
                "HOUR",
                1,
                null,
                booking.getWardCode(),
                shift.getEndAt(),
                Math.max(1, req.requiredStaffCount()),
                null,
                booking.getCustomerId()));
        long additionalPriceVnd = Math.round(hourlyQuote.totalAmountVnd() * (request.additionalMinutes() / 60.0));

        shift.extend(request.additionalMinutes(), additionalPriceVnd, actorId);
        shiftRepository.save(shift);
        booking.adjustTotalVnd(booking.getTotalVnd() + additionalPriceVnd, actorId);
        bookingRepository.save(booking);

        historyRepository.save(new BookingStatusHistory(
                UuidV7.next(now),
                booking.getId(),
                shiftId,
                shift.getStatus().name(),
                shift.getStatus().name(),
                actorId,
                "Extended shift by " + request.additionalMinutes() + " minutes"));

        outbox.record(
                "Shift",
                shiftId,
                "shift.extended",
                new ShiftExtendedEvent(
                        booking.getId(),
                        shiftId,
                        booking.getCustomerId(),
                        shift.effectiveCaregiverAccountId(),
                        request.additionalMinutes(),
                        shift.getExtendedMinutes(),
                        additionalPriceVnd,
                        newEndAt));
        audit.record("SHIFT_EXTENDED", "Shift", shiftId, null);
        return shiftMapper.toShiftResponse(shift);
    }

    @Override
    @Transactional
    public ShiftResponse caregiverCancelShift(Jwt jwt, UUID shiftId, CaregiverCancelShiftRequest request) {
        Shift shift = findShift(shiftId);
        Booking booking = findBooking(shift.getBookingId());
        UUID actorId = BookingActor.accountId(jwt);
        if (!shift.isAssignedToAccount(actorId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không phải nhân viên đang nhận ca này.");
        }
        if (CAREGIVER_NON_CANCELLABLE.contains(shift.getStatus())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "INVALID_SHIFT_STATE",
                    "Không thể hủy ca đã bắt đầu hoặc đã kết thúc.");
        }

        Instant now = Instant.now(clock);
        long minutesBefore = Duration.between(now, shift.getStartAt()).toMinutes();
        if (minutesBefore < 120) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "TOO_LATE_TO_CANCEL",
                    "Không thể tự hủy khi còn dưới 2 giờ trước ca; hãy gọi điều phối để xử lý.");
        }
        if (request.isEmergency()
                && (request.evidenceKey() == null || request.evidenceKey().isBlank())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "CANCELLATION_EVIDENCE_REQUIRED",
                    "Cần tải minh chứng bất khả kháng trước khi hủy ca.");
        }

        String prevStatus = shift.getStatus().name();
        UUID backupCaregiverId = shift.getBackupCaregiverId();
        shift.caregiverCancel(request.reason(), actorId);
        shiftRepository.save(shift);

        List<Shift> bookingShifts = shiftRepository.findByBookingIdOrderByStartAtAsc(booking.getId());
        boolean anyActiveAssigned = bookingShifts.stream()
                .anyMatch(s -> !INACTIVE_SHIFT_STATUSES.contains(s.getStatus()) && Objects.nonNull(s.getCaregiverId()));
        if (!anyActiveAssigned && booking.getStatus() == BookingStatus.CONFIRMED) {
            booking.transitionTo(BookingStatus.SEARCHING, actorId);
            bookingRepository.save(booking);
        }

        historyRepository.save(new BookingStatusHistory(
                UuidV7.next(now),
                booking.getId(),
                shiftId,
                prevStatus,
                ShiftStatus.REPLACED.name(),
                actorId,
                "Caregiver cancelled"));

        boolean lateCancellation = minutesBefore < 24 * 60L;
        outbox.record(
                "Shift",
                shiftId,
                "shift.caregiver-cancelled",
                new ShiftCaregiverCancelledEvent(
                        booking.getId(),
                        shiftId,
                        actorId,
                        booking.getCustomerId(),
                        booking.getWardCode(),
                        shift.getStartAt(),
                        request.isEmergency(),
                        lateCancellation,
                        null,
                        backupCaregiverId,
                        request.isEmergency() ? request.evidenceKey() : null));
        audit.record("SHIFT_CAREGIVER_CANCELLED", "Shift", shiftId, null);
        return shiftMapper.toShiftResponse(shift);
    }

    @Override
    @Transactional(readOnly = true)
    public InternalShiftResponse getInternalShift(UUID shiftId) {
        Shift shift = findShift(shiftId);
        Booking booking = findBooking(shift.getBookingId());
        return shiftMapper.toInternal(shift, booking);
    }

    private Shift findShift(UUID shiftId) {
        return shiftRepository
                .findById(shiftId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca chăm sóc."));
    }

    private Booking findBooking(UUID bookingId) {
        return bookingRepository
                .findById(bookingId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy đơn đặt lịch."));
    }
}
