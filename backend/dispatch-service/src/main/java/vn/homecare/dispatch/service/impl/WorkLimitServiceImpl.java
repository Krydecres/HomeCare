package vn.homecare.dispatch.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.dispatch.entity.BusySlot;
import vn.homecare.dispatch.repository.BusySlotRepository;
import vn.homecare.dispatch.service.WorkLimitService;

@Service
public class WorkLimitServiceImpl implements WorkLimitService {
    private static final ZoneId HOMECARE_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final BusySlotRepository busySlotRepository;

    public WorkLimitServiceImpl(BusySlotRepository busySlotRepository) {
        this.busySlotRepository = busySlotRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public void assertEligible(UUID caregiverId, Instant startAt, Instant endAt) {
        if (!startAt.isBefore(endAt) || Duration.between(startAt, endAt).getSeconds() > 12 * 60L * 60L)
            throw conflict("SHIFT_HOURS_LIMIT", "Một ca không được vượt quá 12 giờ.");
        var existing = busySlotRepository.findByCaregiverId(caregiverId);
        for (BusySlot slot : existing) {
            if (slot.getStartAt().isBefore(endAt) && slot.getEndAt().isAfter(startAt))
                throw conflict("CAREGIVER_ALREADY_BOOKED", "Nhân viên đã có ca trùng thời gian.");
            if (!slot.getEndAt().isAfter(startAt)
                    && Duration.between(slot.getEndAt(), startAt).toMinutes() < 8 * 60L)
                throw conflict("CAREGIVER_REST_PERIOD_REQUIRED", "Cần nghỉ tối thiểu 8 giờ giữa hai ca.");
            if (!slot.getStartAt().isBefore(endAt)
                    && Duration.between(endAt, slot.getStartAt()).toMinutes() < 8 * 60L)
                throw conflict("CAREGIVER_REST_PERIOD_REQUIRED", "Cần nghỉ tối thiểu 8 giờ giữa hai ca.");
        }
        LocalDate shiftDate = startAt.atZone(HOMECARE_ZONE).toLocalDate();
        LocalDate finalDate = endAt.minusNanos(1).atZone(HOMECARE_ZONE).toLocalDate();
        for (LocalDate date = shiftDate; !date.isAfter(finalDate); date = date.plusDays(1)) {
            Instant dayStart = date.atStartOfDay(HOMECARE_ZONE).toInstant();
            Instant dayEnd = date.plusDays(1).atStartOfDay(HOMECARE_ZONE).toInstant();
            long dailySeconds = existing.stream()
                            .mapToLong(s -> overlapSeconds(s.getStartAt(), s.getEndAt(), dayStart, dayEnd))
                            .sum()
                    + overlapSeconds(startAt, endAt, dayStart, dayEnd);
            if (dailySeconds > 12 * 60L * 60L)
                throw conflict("CAREGIVER_DAILY_LIMIT", "Tổng giờ làm mỗi ngày không được vượt 12 giờ.");
        }
        LocalDate monday = shiftDate.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        Instant weekStart = monday.atStartOfDay(HOMECARE_ZONE).toInstant();
        Instant weekEnd = monday.plusDays(7).atStartOfDay(HOMECARE_ZONE).toInstant();
        long weeklySeconds = existing.stream()
                        .mapToLong(s -> overlapSeconds(s.getStartAt(), s.getEndAt(), weekStart, weekEnd))
                        .sum()
                + overlapSeconds(startAt, endAt, weekStart, weekEnd);
        if (weeklySeconds > 60 * 60L * 60L)
            throw conflict("CAREGIVER_WEEKLY_LIMIT", "Tổng giờ làm mỗi tuần không được vượt 60 giờ.");
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEligible(UUID caregiverId, Instant startAt, Instant endAt) {
        try {
            assertEligible(caregiverId, startAt, endAt);
            return true;
        } catch (BusinessException ex) {
            return false;
        }
    }

    @Override
    @Transactional
    public void reserve(UUID caregiverId, UUID shiftId, Instant startAt, Instant endAt) {
        busySlotRepository.createCaregiverLockIfMissing(caregiverId);
        busySlotRepository.lockCaregiver(caregiverId);
        if (busySlotRepository.findByCaregiverIdAndShiftId(caregiverId, shiftId).isPresent()) return;
        assertEligible(caregiverId, startAt, endAt);
        BusySlot slot = new BusySlot();
        slot.setCaregiverId(caregiverId);
        slot.setShiftId(shiftId);
        slot.setStartAt(startAt);
        slot.setEndAt(endAt);
        busySlotRepository.save(slot);
    }

    @Override
    @Transactional
    public void release(UUID shiftId) {
        busySlotRepository.deleteByShiftId(shiftId);
    }

    private static BusinessException conflict(String code, String message) {
        return new BusinessException(HttpStatus.CONFLICT, code, message);
    }

    private static long overlapSeconds(Instant start, Instant end, Instant rangeStart, Instant rangeEnd) {
        Instant overlapStart = start.isAfter(rangeStart) ? start : rangeStart;
        Instant overlapEnd = end.isBefore(rangeEnd) ? end : rangeEnd;
        return overlapStart.isBefore(overlapEnd)
                ? Duration.between(overlapStart, overlapEnd).getSeconds()
                : 0;
    }
}
