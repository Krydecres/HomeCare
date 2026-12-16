package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.dto.request.CandidateSearchRequest;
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
}
