package vn.homecare.dispatch.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.dispatch.entity.BusySlot;
import vn.homecare.dispatch.repository.BusySlotRepository;

class WorkLimitServiceImplTest {

    private final BusySlotRepository busySlotRepository = mock(BusySlotRepository.class);
    private final WorkLimitServiceImpl service = new WorkLimitServiceImpl(busySlotRepository);

    @Test
    void rejectsShiftLongerThanTwelveHoursBeforeLookingUpExistingSlots() {
        Instant start = Instant.parse("2026-12-16T00:00:00Z");
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.assertEligible(UUID.randomUUID(), start, start.plusSeconds(13 * 60 * 60L)));

        assertEquals("SHIFT_HOURS_LIMIT", exception.getErrorCode());
        verifyNoInteractions(busySlotRepository);
    }

    @Test
    void rejectsOverlappingCaregiverShift() {
        UUID caregiverId = UUID.randomUUID();
        Instant start = Instant.parse("2026-12-16T08:00:00Z");
        BusySlot slot = new BusySlot();
        slot.setStartAt(start.minusSeconds(30 * 60L));
        slot.setEndAt(start.plusSeconds(30 * 60L));
        when(busySlotRepository.findByCaregiverId(caregiverId)).thenReturn(List.of(slot));

        BusinessException exception = assertThrows(
                BusinessException.class, () -> service.assertEligible(caregiverId, start, start.plusSeconds(60 * 60L)));

        assertEquals("CAREGIVER_ALREADY_BOOKED", exception.getErrorCode());
    }
}
