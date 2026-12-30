package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.dto.request.CandidateSearchRequest;
import vn.homecare.caregiver.entity.AvailabilityException;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverType;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.ExceptionType;
import vn.homecare.caregiver.entity.LeaveRequest;
import vn.homecare.caregiver.entity.LeaveStatus;
import vn.homecare.caregiver.entity.VerificationDocument;
import vn.homecare.caregiver.entity.WorkArea;
import vn.homecare.caregiver.repository.AvailabilityExceptionRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.LeaveRequestRepository;
import vn.homecare.caregiver.repository.UrgentAvailabilityRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.repository.WeeklyAvailabilityRepository;
import vn.homecare.caregiver.repository.WorkAreaRepository;

class CandidateSearchServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final WorkAreaRepository workAreas = mock(WorkAreaRepository.class);
    private final CaregiverSkillRepository skills = mock(CaregiverSkillRepository.class);
    private final VerificationDocumentRepository documents = mock(VerificationDocumentRepository.class);
    private final WeeklyAvailabilityRepository weekly = mock(WeeklyAvailabilityRepository.class);
    private final LeaveRequestRepository leaves = mock(LeaveRequestRepository.class);
    private final UrgentAvailabilityRepository urgent = mock(UrgentAvailabilityRepository.class);
    private final AvailabilityExceptionRepository exceptions = mock(AvailabilityExceptionRepository.class);
    private final CandidateSearchServiceImpl service = new CandidateSearchServiceImpl(
            caregivers, workAreas, skills, documents, weekly, leaves, urgent, exceptions);

    @Test
    void excludesCaregiverDuringSevenDayCancellationBlock() {
        UUID caregiverId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        Instant start = Instant.now().plusSeconds(3600);
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        caregiver.setCancellationBlockedUntil(Instant.now().plusSeconds(7 * 24 * 3600));
        WorkArea area = new WorkArea();
        area.setCaregiverId(caregiverId);
        area.setLatitude(10.0);
        area.setLongitude(106.0);
        area.setMaxRadiusKm(5);
        area.setServiceIds(new UUID[] {serviceId});
        when(workAreas.findEligibleCaregiverIds(10.0, 106.0, 5, serviceId)).thenReturn(List.of(caregiverId));
        when(workAreas.findNearbyCaregiverIds(10.0, 106.0)).thenReturn(List.of(caregiverId));
        when(workAreas.findByCaregiverId(caregiverId)).thenReturn(java.util.Optional.of(area));
        when(caregivers.findAllById(List.of(caregiverId))).thenReturn(List.of(caregiver));
        var request = new CandidateSearchRequest(
                UUID.randomUUID(),
                serviceId,
                "CARE",
                start,
                start.plusSeconds(3600),
                10.0,
                106.0,
                5,
                false,
                List.of(),
                false,
                true,
                null,
                null,
                20,
                List.of());
        assertTrue(service.search(request).isEmpty());
        assertTrue(service.assess(request).getFirst().exclusionReasons().contains("RECEIVING_BLOCKED"));
    }

    @Test
    void medicalShiftRequiresItsCodeInsideVerifiedLicenseScope() {
        UUID caregiverId = UUID.randomUUID(), serviceId = UUID.randomUUID();
        Instant start = Instant.parse("2027-01-03T10:00:00Z");
        var request = new CandidateSearchRequest(
                UUID.randomUUID(),
                serviceId,
                "MED_002",
                start,
                start.plusSeconds(3600),
                10.0,
                106.0,
                5,
                false,
                List.of(),
                true,
                true,
                null,
                null,
                20,
                List.of());
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        caregiver.setCaregiverType(CaregiverType.NURSE_MEDICAL);
        WorkArea area = new WorkArea();
        area.setCaregiverId(caregiverId);
        area.setLatitude(10.0);
        area.setLongitude(106.0);
        area.setServiceIds(new UUID[] {serviceId});
        VerificationDocument license = new VerificationDocument();
        license.setDocumentType(DocumentType.PRACTICE_LICENSE);
        license.setStatus(DocumentStatus.VERIFIED);
        license.setExpiresAt(LocalDate.of(2028, 1, 1));
        license.setScopeServiceCodes("MED_001");
        when(workAreas.findNearbyCaregiverIds(10.0, 106.0)).thenReturn(List.of(caregiverId));
        when(caregivers.findAllById(List.of(caregiverId))).thenReturn(List.of(caregiver));
        when(workAreas.findByCaregiverId(caregiverId)).thenReturn(java.util.Optional.of(area));
        when(documents.findByCaregiverIdAndDocumentType(caregiverId, DocumentType.PRACTICE_LICENSE))
                .thenReturn(List.of(license));

        assertTrue(service.assess(request).getFirst().exclusionReasons().contains("MEDICAL_LICENSE_REQUIRED"));
        license.setScopeServiceCodes("MED_001,MED_002");
        assertTrue(!service.assess(request).getFirst().exclusionReasons().contains("MEDICAL_LICENSE_REQUIRED"));
    }

    @Test
    void rejectsShiftLongerThanTwelveHoursWithoutQueryingCandidateRepositories() {
        Instant start = Instant.parse("2026-12-16T00:00:00Z");
        var request = new CandidateSearchRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "CARE",
                start,
                start.plusSeconds(12 * 60 * 60L + 1),
                10.0,
                106.0,
                5,
                false,
                java.util.List.of(),
                false,
                true,
                null,
                null,
                20,
                null);

        assertTrue(service.search(request).isEmpty());

        verifyNoInteractions(workAreas, caregivers, skills, documents, weekly, leaves, urgent, exceptions);
    }

    @Test
    void returnsNoCandidatesWhenNoEligibleCaregiverIsInRange() {
        Instant start = Instant.parse("2026-12-16T00:00:00Z");
        var request = new CandidateSearchRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "CARE",
                start,
                start.plusSeconds(3600),
                10.0,
                106.0,
                5,
                false,
                java.util.List.of(),
                false,
                true,
                null,
                null,
                20,
                null);
        org.mockito.Mockito.when(workAreas.findEligibleCaregiverIds(10.0, 106.0, 5, request.serviceId()))
                .thenReturn(java.util.List.of());

        assertTrue(service.search(request).isEmpty());
        verifyNoInteractions(skills, documents, weekly, leaves, urgent, exceptions);
    }

    @Test
    void allDayAvailableExceptionMakesShiftEligibleWithoutWeeklyWindow() {
        UUID caregiverId = UUID.randomUUID();
        AvailabilityException available = new AvailabilityException();
        available.setCaregiverId(caregiverId);
        available.setOnDate(LocalDate.of(2026, 12, 24));
        available.setExceptionType(ExceptionType.AVAILABLE);
        when(weekly.findByCaregiverIdOrderByDayOfWeekAscStartTimeAsc(caregiverId))
                .thenReturn(List.of());
        when(exceptions.findByCaregiverIdOrderByOnDateAsc(caregiverId)).thenReturn(List.of(available));

        assertTrue(service.isAvailableFor(
                caregiverId, Instant.parse("2026-12-24T02:00:00Z"), Instant.parse("2026-12-24T04:00:00Z")));
    }

    @Test
    void pendingLeavePreventsNewOffersDuringTheRequestedInterval() {
        UUID caregiverId = UUID.randomUUID();
        LeaveRequest leave = new LeaveRequest();
        leave.setCaregiverId(caregiverId);
        leave.setStatus(LeaveStatus.PENDING);
        leave.setFromAt(Instant.parse("2030-01-10T02:00:00Z"));
        leave.setToAt(Instant.parse("2030-01-10T06:00:00Z"));
        when(leaves.findByCaregiverIdOrderByFromAtDesc(caregiverId)).thenReturn(List.of(leave));

        assertTrue(service.isOnLeaveFor(
                caregiverId, Instant.parse("2030-01-10T03:00:00Z"), Instant.parse("2030-01-10T05:00:00Z")));
        assertFalse(service.isOnLeaveFor(
                caregiverId, Instant.parse("2030-01-10T06:00:00Z"), Instant.parse("2030-01-10T07:00:00Z")));
    }

    @Test
    void dispatcherAssessmentExplainsRejectedNearbyCaregiver() {
        UUID caregiverId = UUID.randomUUID(), serviceId = UUID.randomUUID();
        Instant start = Instant.parse("2027-01-03T10:00:00Z");
        var request = new CandidateSearchRequest(
                UUID.randomUUID(),
                serviceId,
                "CARE",
                start,
                start.plusSeconds(3600),
                10.0,
                106.0,
                5,
                false,
                List.of("BASIC_ADL"),
                false,
                true,
                "C1",
                null,
                20,
                List.of());
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        WorkArea area = new WorkArea();
        area.setCaregiverId(caregiverId);
        area.setLatitude(10.0);
        area.setLongitude(106.0);
        area.setServiceIds(new UUID[] {serviceId});
        when(workAreas.findNearbyCaregiverIds(10.0, 106.0)).thenReturn(List.of(caregiverId));
        when(caregivers.findAllById(List.of(caregiverId))).thenReturn(List.of(caregiver));
        when(workAreas.findByCaregiverId(caregiverId)).thenReturn(java.util.Optional.of(area));

        var assessment = service.assess(request).getFirst();

        assertTrue(assessment.exclusionReasons().contains("CAREGIVER_NOT_ACTIVE"));
        assertTrue(assessment.exclusionReasons().contains("REQUIRED_SKILL_MISSING"));
    }
}
