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
import vn.homecare.caregiver.client.CatalogRequirementClient;
import vn.homecare.caregiver.dto.request.UpdateWeeklyAvailabilityRequest;
import vn.homecare.caregiver.dto.request.UpdateWorkAreaRequest;
import vn.homecare.caregiver.dto.response.ServiceRequirementResponse;
import vn.homecare.caregiver.entity.AvailabilityException;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.ExceptionType;
import vn.homecare.caregiver.repository.AvailabilityExceptionRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.LeaveRequestRepository;
import vn.homecare.caregiver.repository.UrgentAvailabilityRepository;
import vn.homecare.caregiver.repository.WeeklyAvailabilityRepository;
import vn.homecare.caregiver.repository.WorkAreaRepository;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

class AvailabilityServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final WeeklyAvailabilityRepository weekly = mock(WeeklyAvailabilityRepository.class);
    private final WorkAreaRepository workAreas = mock(WorkAreaRepository.class);
    private final CatalogRequirementClient catalog = mock(CatalogRequirementClient.class);
    private final CaregiverSkillRepository skills = mock(CaregiverSkillRepository.class);
    private final AvailabilityExceptionRepository exceptions = mock(AvailabilityExceptionRepository.class);
    private final AvailabilityServiceImpl service = new AvailabilityServiceImpl(
            caregivers,
            weekly,
            exceptions,
            mock(LeaveRequestRepository.class),
            workAreas,
            mock(UrgentAvailabilityRepository.class),
            mock(OutboxEventRecorder.class),
            catalog,
            skills);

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
    void rejectsServiceAboveVerifiedCompetencyBeforeSavingWorkArea() {
        UUID accountId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(catalog.getRequirements(serviceId))
                .thenReturn(new ServiceRequirementResponse(
                        serviceId, "NURSING", "MEDICAL_CARE", true, false, "NURSE", "C3", 1, 1, List.of()));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.updateWorkArea(
                        accountId, new UpdateWorkAreaRequest(10.8, 106.6, 10, List.of(serviceId))));

        assertEquals("SERVICE_NOT_ELIGIBLE", error.getErrorCode());
        verifyNoInteractions(workAreas);
    }

    @Test
    void eligibleServiceListExcludesServicesAboveCaregiverLevel() {
        UUID accountId = UUID.randomUUID();
        UUID allowedId = UUID.randomUUID();
        UUID restrictedId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        when(skills.findByCaregiverId(caregiver.getId())).thenReturn(List.of());
        when(catalog.getRequirements(allowedId))
                .thenReturn(new ServiceRequirementResponse(
                        allowedId, "CARE", "DAILY", false, false, "CARE_WORKER", "C1", 1, 1, List.of()));
        when(catalog.getRequirements(restrictedId))
                .thenReturn(new ServiceRequirementResponse(
                        restrictedId, "ADVANCED", "DAILY", false, false, "CARE_WORKER", "C3", 1, 1, List.of()));

        assertEquals(List.of(allowedId), service.eligibleServiceIds(accountId, List.of(allowedId, restrictedId)));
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
