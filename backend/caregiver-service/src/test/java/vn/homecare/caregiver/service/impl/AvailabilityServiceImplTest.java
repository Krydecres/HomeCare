package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import vn.homecare.caregiver.client.BookingLeaveClient;
import vn.homecare.caregiver.client.CatalogRequirementClient;
import vn.homecare.caregiver.dto.request.CreateLeaveRequest;
import vn.homecare.caregiver.dto.request.UpdateWeeklyAvailabilityRequest;
import vn.homecare.caregiver.dto.request.UpdateWorkAreaRequest;
import vn.homecare.caregiver.dto.response.ServiceRequirementResponse;
import vn.homecare.caregiver.dto.response.ShiftSummaryResponse;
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
    private final BookingLeaveClient bookingLeave = mock(BookingLeaveClient.class);
    private final LeaveRequestRepository leaves = mock(LeaveRequestRepository.class);
    private final AvailabilityExceptionRepository exceptions = mock(AvailabilityExceptionRepository.class);
    private final AvailabilityServiceImpl service = new AvailabilityServiceImpl(
            caregivers,
            weekly,
            exceptions,
            leaves,
            workAreas,
            mock(UrgentAvailabilityRepository.class),
            mock(OutboxEventRecorder.class),
            catalog,
            skills,
            bookingLeave);

    @Test
    void leaveRequiresConfirmationBeforeCancellingAnAssignedShift() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        var from = java.time.Instant.now().plus(java.time.Duration.ofDays(3));
        var to = from.plus(java.time.Duration.ofDays(1));
        when(bookingLeave.listMyShifts("Bearer token", from, to))
                .thenReturn(List.of(new ShiftSummaryResponse(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "S-1",
                        null,
                        null,
                        from.plusSeconds(3600),
                        from.plusSeconds(7200),
                        "ASSIGNED",
                        caregiver.getId(),
                        null,
                        0,
                        "21550",
                        null)));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.requestLeave(accountId, "token", new CreateLeaveRequest(from, to, "Nghỉ", false)));

        assertEquals("HAS_ASSIGNED_SHIFTS", error.getErrorCode());
        verifyNoInteractions(weekly, workAreas);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"0, false", "1, true"})
    void confirmedLeaveCancelsAssignedShiftAndBlocksNewOffers(long extraSeconds, boolean noticeRequired) {
        UUID accountId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        var from = java.time.Instant.now().plus(java.time.Duration.ofDays(3));
        var to = from.plus(java.time.Duration.ofDays(14)).plusSeconds(extraSeconds);
        when(bookingLeave.listMyShifts("Bearer token", from, to))
                .thenReturn(List.of(new ShiftSummaryResponse(
                        shiftId,
                        UUID.randomUUID(),
                        "S-1",
                        null,
                        null,
                        from.plusSeconds(3600),
                        from.plusSeconds(7200),
                        "ASSIGNED",
                        caregiver.getId(),
                        null,
                        0,
                        "21550",
                        null)));
        when(leaves.save(org.mockito.ArgumentMatchers.any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.requestLeave(accountId, "token", new CreateLeaveRequest(from, to, "Nghỉ", true));

        assertEquals("APPROVED", response.status());
        assertTrue(response.conflictingShifts());
        assertEquals(noticeRequired, response.recurringShiftNoticeRequired());
        verify(bookingLeave)
                .cancelShift(
                        org.mockito.ArgumentMatchers.eq("Bearer token"),
                        org.mockito.ArgumentMatchers.eq(shiftId),
                        org.mockito.ArgumentMatchers.any());
    }

    @Test
    void imminentShiftRequiresDispatcherBeforeLeaveIsApproved() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        var from = java.time.Instant.now().plus(java.time.Duration.ofMinutes(30));
        var to = from.plus(java.time.Duration.ofDays(1));
        when(bookingLeave.listMyShifts("Bearer token", from, to))
                .thenReturn(List.of(new ShiftSummaryResponse(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "S-2",
                        null,
                        null,
                        from.plusSeconds(3600),
                        from.plusSeconds(7200),
                        "ASSIGNED",
                        caregiver.getId(),
                        null,
                        0,
                        "21550",
                        null)));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.requestLeave(accountId, "token", new CreateLeaveRequest(from, to, "Nghỉ", true)));

        assertEquals("TOO_LATE_TO_CANCEL", error.getErrorCode());
        verify(bookingLeave).listMyShifts("Bearer token", from, to);
        verifyNoMoreInteractions(bookingLeave);
        verifyNoInteractions(leaves);
    }

    @Test
    void secondShiftCancelFailsReturnsPartialFailureAndDoesNotSaveLeave() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));
        var from = java.time.Instant.now().plus(java.time.Duration.ofHours(5));
        var to = from.plus(java.time.Duration.ofDays(2));
        UUID shift1 = UUID.randomUUID();
        UUID shift2 = UUID.randomUUID();
        when(bookingLeave.listMyShifts("Bearer token", from, to))
                .thenReturn(List.of(
                        new ShiftSummaryResponse(
                                shift1,
                                UUID.randomUUID(),
                                "S-1",
                                null,
                                null,
                                from.plusSeconds(3600),
                                from.plusSeconds(7200),
                                "ASSIGNED",
                                caregiver.getId(),
                                null,
                                0,
                                "21550",
                                null),
                        new ShiftSummaryResponse(
                                shift2,
                                UUID.randomUUID(),
                                "S-2",
                                null,
                                null,
                                from.plusSeconds(10800),
                                from.plusSeconds(14400),
                                "ASSIGNED",
                                caregiver.getId(),
                                null,
                                0,
                                "21550",
                                null)));
        org.mockito.Mockito.doThrow(new org.springframework.web.client.RestClientException("timeout"))
                .when(bookingLeave)
                .cancelShift(
                        org.mockito.ArgumentMatchers.eq("Bearer token"),
                        org.mockito.ArgumentMatchers.eq(shift2),
                        org.mockito.ArgumentMatchers.any());

        when(leaves.save(org.mockito.ArgumentMatchers.any())).thenAnswer(inv -> inv.getArgument(0));
        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.requestLeave(accountId, "token", new CreateLeaveRequest(from, to, "Nghỉ", true)));

        assertEquals("SHIFT_TRANSFER_PARTIAL_FAILURE", error.getErrorCode());
        verify(bookingLeave)
                .cancelShift(
                        org.mockito.ArgumentMatchers.eq("Bearer token"),
                        org.mockito.ArgumentMatchers.eq(shift1),
                        org.mockito.ArgumentMatchers.any());
        verify(bookingLeave)
                .cancelShift(
                        org.mockito.ArgumentMatchers.eq("Bearer token"),
                        org.mockito.ArgumentMatchers.eq(shift2),
                        org.mockito.ArgumentMatchers.any());
        verify(leaves)
                .save(org.mockito.ArgumentMatchers.argThat(
                        l -> l.getStatus() == vn.homecare.caregiver.entity.LeaveStatus.PENDING));
        verify(leaves, org.mockito.Mockito.never())
                .save(org.mockito.ArgumentMatchers.argThat(
                        l -> l.getStatus() == vn.homecare.caregiver.entity.LeaveStatus.APPROVED));
    }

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
