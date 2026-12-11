package vn.homecare.booking.service.impl;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.booking.dto.request.ShiftSearchRequest;
import vn.homecare.booking.dto.response.InternalShiftResponse;
import vn.homecare.booking.dto.response.ShiftDetailResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;
import vn.homecare.booking.mapper.ShiftMapper;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.ShiftService;
import vn.homecare.common.exception.BusinessException;

@Service
public class ShiftServiceImpl implements ShiftService {

    private final ShiftRepository shiftRepository;
    private final BookingRepository bookingRepository;
    private final ShiftMapper shiftMapper;

    public ShiftServiceImpl(
            ShiftRepository shiftRepository, BookingRepository bookingRepository, ShiftMapper shiftMapper) {
        this.shiftRepository = shiftRepository;
        this.bookingRepository = bookingRepository;
        this.shiftMapper = shiftMapper;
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
        List<Shift> shifts = shiftRepository.searchCaregiverShifts(
                caregiverId,
                request == null ? null : request.from(),
                request == null ? null : request.to(),
                statuses.isEmpty(),
                statuses);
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
        Booking booking = bookingRepository
                .findById(shift.getBookingId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy đơn đặt lịch."));

        boolean isDispatcherOrAdmin = BookingActor.hasRole(jwt, "DISPATCHER") || BookingActor.hasRole(jwt, "ADMIN");
        UUID actorId = BookingActor.accountId(jwt);
        boolean isOwnerCustomer =
                BookingActor.hasRole(jwt, "CUSTOMER") && booking.getCustomerId().equals(actorId);
        boolean isAssignedCaregiver = BookingActor.hasRole(jwt, "CAREGIVER")
                && (actorId.equals(shift.getCaregiverId()) || actorId.equals(shift.getBackupCaregiverId()));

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
    @Transactional(readOnly = true)
    public InternalShiftResponse getInternalShift(UUID shiftId) {
        Shift shift = findShift(shiftId);
        Booking booking = bookingRepository
                .findById(shift.getBookingId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy đơn đặt lịch."));
        return shiftMapper.toInternal(shift, booking);
    }

    private Shift findShift(UUID shiftId) {
        return shiftRepository
                .findById(shiftId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca chăm sóc."));
    }
}
