package vn.homecare.caregiver.service.impl;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import vn.homecare.caregiver.client.BookingLeaveClient;
import vn.homecare.caregiver.client.CatalogRequirementClient;
import vn.homecare.caregiver.dto.request.CaregiverCancelShiftRequest;
import vn.homecare.caregiver.dto.request.CreateAvailabilityExceptionRequest;
import vn.homecare.caregiver.dto.request.CreateLeaveRequest;
import vn.homecare.caregiver.dto.request.UpdateUrgentAvailabilityRequest;
import vn.homecare.caregiver.dto.request.UpdateWeeklyAvailabilityRequest;
import vn.homecare.caregiver.dto.request.UpdateWorkAreaRequest;
import vn.homecare.caregiver.dto.response.AvailabilityExceptionResponse;
import vn.homecare.caregiver.dto.response.AvailabilityResponse;
import vn.homecare.caregiver.dto.response.LeaveRequestResponse;
import vn.homecare.caregiver.dto.response.ServiceRequirementResponse;
import vn.homecare.caregiver.dto.response.ShiftSummaryResponse;
import vn.homecare.caregiver.dto.response.UrgentAvailabilityResponse;
import vn.homecare.caregiver.dto.response.WorkAreaResponse;
import vn.homecare.caregiver.entity.AvailabilityException;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverType;
import vn.homecare.caregiver.entity.ExceptionType;
import vn.homecare.caregiver.entity.LeaveRequest;
import vn.homecare.caregiver.entity.LeaveStatus;
import vn.homecare.caregiver.entity.SkillSource;
import vn.homecare.caregiver.entity.UrgentAvailability;
import vn.homecare.caregiver.entity.WeeklyAvailability;
import vn.homecare.caregiver.entity.WorkArea;
import vn.homecare.caregiver.repository.AvailabilityExceptionRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.LeaveRequestRepository;
import vn.homecare.caregiver.repository.UrgentAvailabilityRepository;
import vn.homecare.caregiver.repository.WeeklyAvailabilityRepository;
import vn.homecare.caregiver.repository.WorkAreaRepository;
import vn.homecare.caregiver.service.AvailabilityService;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.outbox.UuidV7;

@Service
public class AvailabilityServiceImpl implements AvailabilityService {
    private final CaregiverRepository caregiverRepository;
    private final WeeklyAvailabilityRepository weeklyRepository;
    private final AvailabilityExceptionRepository exceptionRepository;
    private final LeaveRequestRepository leaveRepository;
    private final WorkAreaRepository workAreaRepository;
    private final UrgentAvailabilityRepository urgentRepository;
    private final OutboxEventRecorder outbox;
    private final CatalogRequirementClient catalogRequirementClient;
    private final CaregiverSkillRepository skillRepository;
    private final BookingLeaveClient bookingLeaveClient;

    public AvailabilityServiceImpl(
            CaregiverRepository caregiverRepository,
            WeeklyAvailabilityRepository weeklyRepository,
            AvailabilityExceptionRepository exceptionRepository,
            LeaveRequestRepository leaveRepository,
            WorkAreaRepository workAreaRepository,
            UrgentAvailabilityRepository urgentRepository,
            OutboxEventRecorder outbox,
            CatalogRequirementClient catalogRequirementClient,
            CaregiverSkillRepository skillRepository,
            BookingLeaveClient bookingLeaveClient) {
        this.caregiverRepository = caregiverRepository;
        this.weeklyRepository = weeklyRepository;
        this.exceptionRepository = exceptionRepository;
        this.leaveRepository = leaveRepository;
        this.workAreaRepository = workAreaRepository;
        this.urgentRepository = urgentRepository;
        this.outbox = outbox;
        this.catalogRequirementClient = catalogRequirementClient;
        this.skillRepository = skillRepository;
        this.bookingLeaveClient = bookingLeaveClient;
    }

    @Override
    @Transactional
    public AvailabilityResponse updateWeekly(UUID accountId, UpdateWeeklyAvailabilityRequest request) {
        Caregiver caregiver = requireActive(accountId);
        for (UpdateWeeklyAvailabilityRequest.Window window : request.windows()) {
            if (window.day() == null
                    || window.start() == null
                    || window.end() == null
                    || !window.start().isBefore(window.end()))
                throw invalid("AVAILABILITY_WINDOW_INVALID", "Khung giờ rảnh không hợp lệ.");
        }
        weeklyRepository.deleteByCaregiverId(caregiver.getId());
        List<WeeklyAvailability> values = request.windows().stream()
                .map(window -> {
                    WeeklyAvailability value = new WeeklyAvailability();
                    value.setId(UuidV7.next(Instant.now()));
                    value.setCaregiverId(caregiver.getId());
                    value.setDayOfWeek(window.day().getValue());
                    value.setStartTime(window.start());
                    value.setEndTime(window.end());
                    return value;
                })
                .toList();
        weeklyRepository.saveAll(values);
        recordAvailabilityChange(caregiver.getId());
        return new AvailabilityResponse(values.stream()
                .map(v -> new AvailabilityResponse.Window(
                        DayOfWeek.of(v.getDayOfWeek()), v.getStartTime(), v.getEndTime()))
                .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AvailabilityResponse getWeekly(UUID accountId) {
        Caregiver caregiver = requireActive(accountId);
        return new AvailabilityResponse(
                weeklyRepository.findByCaregiverIdOrderByDayOfWeekAscStartTimeAsc(caregiver.getId()).stream()
                        .map(value -> new AvailabilityResponse.Window(
                                DayOfWeek.of(value.getDayOfWeek()), value.getStartTime(), value.getEndTime()))
                        .toList());
    }

    @Override
    @Transactional
    public AvailabilityExceptionResponse createException(UUID accountId, CreateAvailabilityExceptionRequest request) {
        Caregiver caregiver = requireActive(accountId);
        if ((request.start() == null) != (request.end() == null)
                || (request.start() != null && !request.start().isBefore(request.end())))
            throw invalid("AVAILABILITY_EXCEPTION_INVALID", "Ngoại lệ giờ rảnh không hợp lệ.");
        ExceptionType type;
        try {
            type = ExceptionType.valueOf(request.type().toUpperCase(java.util.Locale.ROOT));
        } catch (RuntimeException ex) {
            throw invalid("AVAILABILITY_EXCEPTION_INVALID", "Loại ngoại lệ không hợp lệ.");
        }
        AvailabilityException value = new AvailabilityException();
        value.setCaregiverId(caregiver.getId());
        value.setOnDate(request.date());
        value.setStartTime(request.start());
        value.setEndTime(request.end());
        value.setExceptionType(type);
        AvailabilityException saved = exceptionRepository.save(value);
        recordAvailabilityChange(caregiver.getId());
        return new AvailabilityExceptionResponse(
                saved.getId(), saved.getOnDate(), saved.getStartTime(), saved.getEndTime(), type.name());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailabilityExceptionResponse> getExceptions(UUID accountId) {
        Caregiver caregiver = requireActive(accountId);
        return exceptionRepository.findByCaregiverIdOrderByOnDateAsc(caregiver.getId()).stream()
                .map(value -> new AvailabilityExceptionResponse(
                        value.getId(),
                        value.getOnDate(),
                        value.getStartTime(),
                        value.getEndTime(),
                        value.getExceptionType().name()))
                .toList();
    }

    @Override
    public LeaveRequestResponse requestLeave(UUID accountId, String accessToken, CreateLeaveRequest request) {
        Caregiver caregiver = requireActive(accountId);
        if (!request.fromAt().isBefore(request.toAt()))
            throw invalid("LEAVE_RANGE_INVALID", "Khoảng thời gian nghỉ không hợp lệ.");
        if (request.fromAt().isBefore(Instant.now()))
            throw invalid("LEAVE_START_IN_PAST", "Ngày bắt đầu nghỉ phải ở tương lai.");
        String authorization = "Bearer " + accessToken;
        List<ShiftSummaryResponse> affected =
                listBookingShifts(authorization, request.fromAt(), request.toAt()).stream()
                        .filter(shift ->
                                !List.of("CANCELLED", "COMPLETED", "REPLACED").contains(shift.status())
                                        && shift.startAt().isBefore(request.toAt())
                                        && shift.endAt().isAfter(request.fromAt()))
                        .toList();
        if (!affected.isEmpty() && !request.confirmShiftTransfer())
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "HAS_ASSIGNED_SHIFTS",
                    "Cần xác nhận chuyển các ca đã nhận trước khi đăng ký nghỉ.");
        Instant earliestAllowed = Instant.now().plus(java.time.Duration.ofHours(2));
        if (affected.stream().anyMatch(shift -> shift.startAt().isBefore(earliestAllowed)))
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "TOO_LATE_TO_CANCEL",
                    "Ca sắp bắt đầu trong 2 giờ; cần gọi điều phối để đăng ký nghỉ.");
        LeaveRequest value = leaveRepository
                .findFirstByCaregiverIdAndFromAtAndToAtAndStatus(
                        caregiver.getId(), request.fromAt(), request.toAt(), LeaveStatus.PENDING)
                .orElseGet(() -> {
                    LeaveRequest created = new LeaveRequest();
                    created.setCaregiverId(caregiver.getId());
                    created.setFromAt(request.fromAt());
                    created.setToAt(request.toAt());
                    created.setStatus(LeaveStatus.PENDING);
                    return created;
                });
        value.setReason(request.reason().strip());
        value = leaveRepository.save(value);
        List<UUID> cancelledShiftIds = new java.util.ArrayList<>();
        for (ShiftSummaryResponse shift : affected) {
            try {
                bookingLeaveClient.cancelShift(
                        authorization,
                        shift.id(),
                        new CaregiverCancelShiftRequest(request.reason().strip(), false));
                cancelledShiftIds.add(shift.id());
            } catch (HttpClientErrorException exception) {
                if (exception.getStatusCode().value() == 422)
                    throw new BusinessException(
                            HttpStatus.UNPROCESSABLE_CONTENT,
                            "TOO_LATE_TO_CANCEL",
                            "Ca không thể tự hủy; cần gọi điều phối để đăng ký nghỉ.");
                if (!cancelledShiftIds.isEmpty())
                    throw new BusinessException(
                            HttpStatus.CONFLICT,
                            "SHIFT_TRANSFER_PARTIAL_FAILURE",
                            "Đã hủy " + cancelledShiftIds.size() + " ca nhưng ca tiếp theo lỗi; vui lòng thử lại.");
                throw new BusinessException(
                        HttpStatus.CONFLICT, "SHIFT_TRANSFER_FAILED", "Không thể chuyển ca đã nhận.");
            } catch (RestClientException exception) {
                if (!cancelledShiftIds.isEmpty())
                    throw new BusinessException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "SHIFT_TRANSFER_PARTIAL_FAILURE",
                            "Đã hủy " + cancelledShiftIds.size() + " ca nhưng mất kết nối; vui lòng thử lại.");
                throw new BusinessException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "BOOKING_UNAVAILABLE",
                        "Chưa thể kiểm tra ca đã nhận; vui lòng thử lại sau.");
            }
        }
        value.setStatus(LeaveStatus.APPROVED);
        LeaveRequest saved = leaveRepository.save(value);
        return new LeaveRequestResponse(
                saved.getId(),
                saved.getFromAt(),
                saved.getToAt(),
                saved.getReason(),
                saved.getStatus().name(),
                !affected.isEmpty(),
                java.time.Duration.between(request.fromAt(), request.toAt()).compareTo(java.time.Duration.ofDays(14))
                        > 0);
    }

    private List<ShiftSummaryResponse> listBookingShifts(String authorization, Instant from, Instant to) {
        try {
            return bookingLeaveClient.listMyShifts(authorization, from, to);
        } catch (RestClientException exception) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "BOOKING_UNAVAILABLE",
                    "Chưa thể kiểm tra ca đã nhận; vui lòng thử lại sau.");
        }
    }

    @Override
    @Transactional
    public WorkAreaResponse updateWorkArea(UUID accountId, UpdateWorkAreaRequest request) {
        Caregiver caregiver = requireActive(accountId);
        if (request.latitude() < -90
                || request.latitude() > 90
                || request.longitude() < -180
                || request.longitude() > 180) throw invalid("WORK_AREA_COORDINATES_INVALID", "Tọa độ không hợp lệ.");
        if (request.radiusKm() < 2 || request.radiusKm() > 30)
            throw invalid("WORK_AREA_RADIUS_INVALID", "Bán kính phải từ 2 đến 30 km.");
        if (request.serviceIds() != null) {
            for (UUID serviceId : request.serviceIds()) {
                if (!isEligible(caregiver, serviceId))
                    throw invalid("SERVICE_NOT_ELIGIBLE", "Nhân viên chưa đủ điều kiện nhận dịch vụ.");
            }
        }
        WorkArea area = workAreaRepository.findByCaregiverId(caregiver.getId()).orElseGet(() -> {
            WorkArea created = new WorkArea();
            created.setCaregiverId(caregiver.getId());
            return created;
        });
        area.setLatitude(request.latitude());
        area.setLongitude(request.longitude());
        area.setMaxRadiusKm(request.radiusKm());
        if (request.serviceIds() != null)
            area.setServiceIds(request.serviceIds().toArray(UUID[]::new));
        WorkArea saved = workAreaRepository.save(area);
        recordAvailabilityChange(caregiver.getId());
        return new WorkAreaResponse(
                saved.getLatitude(), saved.getLongitude(), saved.getMaxRadiusKm(), List.of(saved.getServiceIds()));
    }

    @Override
    @Transactional(readOnly = true)
    public WorkAreaResponse getWorkArea(UUID accountId) {
        Caregiver caregiver = requireActive(accountId);
        WorkArea area = workAreaRepository
                .findByCaregiverId(caregiver.getId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "WORK_AREA_NOT_FOUND", "Chưa thiết lập khu vực nhận việc."));
        return new WorkAreaResponse(
                area.getLatitude(), area.getLongitude(), area.getMaxRadiusKm(), List.of(area.getServiceIds()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> eligibleServiceIds(UUID accountId, List<UUID> serviceIds) {
        Caregiver caregiver = requireActive(accountId);
        if (serviceIds == null || serviceIds.size() > 100)
            throw invalid("SERVICE_LIST_INVALID", "Danh sách dịch vụ không hợp lệ.");
        return serviceIds.stream()
                .filter(serviceId -> isEligible(caregiver, serviceId))
                .toList();
    }

    private boolean isEligible(Caregiver caregiver, UUID serviceId) {
        if (serviceId == null) return false;
        ServiceRequirementResponse requirement;
        try {
            requirement = catalogRequirementClient.getRequirements(serviceId);
        } catch (RuntimeException ex) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SERVICE_REQUIREMENTS_UNAVAILABLE",
                    "Chưa lấy được yêu cầu năng lực của dịch vụ.");
        }
        if (requirement == null || !serviceId.equals(requirement.careServiceId())) return false;
        if ((requirement.requiresMedical() || "NURSE".equals(requirement.staffType()))
                && caregiver.getCaregiverType() != CaregiverType.NURSE_MEDICAL) return false;
        if (requirement.minLevel() != null && caregiver.getLevel().name().compareTo(requirement.minLevel()) < 0)
            return false;
        var verifiedSkills = skillRepository.findByCaregiverId(caregiver.getId()).stream()
                .filter(skill -> skill.getSource() != SkillSource.SELF_REPORTED)
                .map(skill -> skill.getSkillCode().toLowerCase(java.util.Locale.ROOT))
                .collect(java.util.stream.Collectors.toSet());
        return requirement.requiredSkills() == null
                || requirement.requiredSkills().stream()
                        .map(skill -> skill.toLowerCase(java.util.Locale.ROOT))
                        .allMatch(verifiedSkills::contains);
    }

    @Override
    @Transactional
    public UrgentAvailabilityResponse updateUrgent(UUID accountId, UpdateUrgentAvailabilityRequest request) {
        Caregiver caregiver = requireActive(accountId);
        if (caregiver.isProbation() && request.enabled())
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "URGENT_AVAILABILITY_OFFICIAL_ONLY",
                    "Chỉ nhân viên chính thức mới bật được nhận ca gấp.");
        UrgentAvailability value = urgentRepository
                .findByCaregiverId(caregiver.getId())
                .orElseGet(() -> {
                    UrgentAvailability created = new UrgentAvailability();
                    created.setCaregiverId(caregiver.getId());
                    return created;
                });
        if (request.enabled()) {
            if (request.latitude() == null || request.longitude() == null)
                throw invalid("LOCATION_PERMISSION_REQUIRED", "Cần quyền vị trí để bật nhận ca gấp.");
            value.setEnabledUntil(Instant.now().plus(java.time.Duration.ofHours(4)));
            value.setLatitude(request.latitude());
            value.setLongitude(request.longitude());
            value.setLastSeenAt(Instant.now());
        } else {
            value.setEnabledUntil(Instant.now());
            value.setLatitude(null);
            value.setLongitude(null);
            value.setLastSeenAt(null);
        }
        UrgentAvailability saved = urgentRepository.save(value);
        recordAvailabilityChange(caregiver.getId());
        return new UrgentAvailabilityResponse(request.enabled(), saved.getEnabledUntil(), saved.getLastSeenAt(), false);
    }

    @Override
    @Transactional
    public UrgentAvailabilityResponse heartbeatUrgent(UUID accountId, UpdateUrgentAvailabilityRequest request) {
        Caregiver caregiver = requireActive(accountId);
        UrgentAvailability value = urgentRepository
                .findByCaregiverId(caregiver.getId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT, "URGENT_AVAILABILITY_NOT_ENABLED", "Chưa bật chế độ nhận ca gấp."));
        Instant now = Instant.now();
        if (!value.getEnabledUntil().isAfter(now))
            throw new BusinessException(
                    HttpStatus.CONFLICT, "URGENT_AVAILABILITY_EXPIRED", "Chế độ nhận ca gấp đã hết hạn.");
        if (request.latitude() == null || request.longitude() == null)
            throw invalid("LOCATION_PERMISSION_REQUIRED", "Cần quyền vị trí để tiếp tục nhận ca gấp.");
        value.setLatitude(request.latitude());
        value.setLongitude(request.longitude());
        value.setLastSeenAt(now);
        UrgentAvailability saved = urgentRepository.save(value);
        return new UrgentAvailabilityResponse(true, saved.getEnabledUntil(), saved.getLastSeenAt(), false);
    }

    @Override
    @Transactional
    public void disableUrgentForShiftStart(UUID caregiverId) {
        urgentRepository.findByCaregiverId(caregiverId).ifPresent(value -> {
            value.setEnabledUntil(Instant.now());
            value.setLatitude(null);
            value.setLongitude(null);
            value.setLastSeenAt(null);
            urgentRepository.save(value);
        });
    }

    @Override
    @Transactional
    public int purgeExpiredUrgentLocations(Instant cutoff) {
        return urgentRepository.purgeStaleLocations(cutoff);
    }

    private Caregiver requireActive(UUID accountId) {
        Caregiver caregiver = caregiverRepository
                .findByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CAREGIVER_PROFILE_NOT_FOUND", "Không tìm thấy hồ sơ nhân viên."));
        if (caregiver.getStatus() != CaregiverStatus.ACTIVE)
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "CAREGIVER_NOT_ACTIVE", "Hồ sơ nhân viên chưa được duyệt hoạt động.");
        return caregiver;
    }

    private void recordAvailabilityChange(UUID caregiverId) {
        outbox.record(
                "Caregiver",
                caregiverId,
                "caregiver.availability-changed",
                java.util.Map.of("caregiverId", caregiverId));
    }

    private static BusinessException invalid(String code, String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, code, message);
    }
}
