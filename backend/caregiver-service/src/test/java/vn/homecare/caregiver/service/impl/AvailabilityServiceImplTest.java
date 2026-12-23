package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import vn.homecare.caregiver.dto.request.UpdateWeeklyAvailabilityRequest;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.AvailabilityException;
import vn.homecare.caregiver.entity.ExceptionType;
import vn.homecare.caregiver.repository.AvailabilityExceptionRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.LeaveRequestRepository;
import vn.homecare.caregiver.repository.UrgentAvailabilityRepository;
import vn.homecare.caregiver.repository.WeeklyAvailabilityRepository;
import vn.homecare.caregiver.repository.WorkAreaRepository;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

class AvailabilityServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final WeeklyAvailabilityRepository weekly = mock(WeeklyAvailabilityRepository.class);
    private final AvailabilityExceptionRepository exceptions = mock(AvailabilityExceptionRepository.class);
    private final AvailabilityServiceImpl service = new AvailabilityServiceImpl(
            caregivers,
            weekly,
            exceptions,
            mock(LeaveRequestRepository.class),
            mock(WorkAreaRepository.class),
            mock(UrgentAvailabilityRepository.class),
            mock(OutboxEventRecorder.class));

    @Test
    void rejectsInvalidWeeklyWindowBeforeReplacingExistingAvailability() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        var request = new UpdateWeeklyAvailabilityRequest(List.of(
                new UpdateWeeklyAvailabilityRequest.Window(DayOfWeek.MONDAY, LocalTime.NOON, LocalTime.of(10, 0))));

        BusinessException error = assertThrows(BusinessException.class, () -> service.updateWeekly(accountId, request));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals("AVAILABILITY_WINDOW_INVALID", error.getErrorCode());
        verifyNoInteractions(weekly);
    }

    @Test
    void refusesAvailabilityChangesForInactiveCaregiver() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setStatus(CaregiverStatus.PENDING_VERIFICATION);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.updateWeekly(accountId, new UpdateWeeklyAvailabilityRequest(List.of())));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(weekly, org.mockito.Mockito.never()).deleteByCaregiverId(caregiver.getId());
    }

    @Test
    void listsOnlyCurrentCaregiverDailyExceptions() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        AvailabilityException value = new AvailabilityException();
        value.setId(UUID.randomUUID());
        value.setCaregiverId(caregiver.getId());
        value.setOnDate(LocalDate.of(2026, 12, 24));
        value.setStartTime(LocalTime.of(9, 0));
        value.setEndTime(LocalTime.of(12, 0));
        value.setExceptionType(ExceptionType.BUSY);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(exceptions.findByCaregiverIdOrderByOnDateAsc(caregiver.getId())).thenReturn(List.of(value));

        var result = service.getExceptions(accountId);

        assertEquals(1, result.size());
        assertEquals("BUSY", result.get(0).type());
        verify(exceptions).findByCaregiverIdOrderByOnDateAsc(caregiver.getId());
    }
}
