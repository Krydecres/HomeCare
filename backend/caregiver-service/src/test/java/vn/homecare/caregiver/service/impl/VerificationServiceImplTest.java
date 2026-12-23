package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.entity.TrainingCourse;
import vn.homecare.caregiver.entity.TrainingProgress;
import vn.homecare.caregiver.mapper.CaregiverMapper;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.repository.TrainingCourseRepository;
import vn.homecare.caregiver.repository.TrainingProgressRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.storage.FileStorageService;

class VerificationServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final TrainingCourseRepository courses = mock(TrainingCourseRepository.class);
    private final TrainingProgressRepository progress = mock(TrainingProgressRepository.class);
    private final VerificationServiceImpl service = new VerificationServiceImpl(
            caregivers,
            mock(VerificationDocumentRepository.class),
            mock(VerificationCheckRepository.class),
            mock(CaregiverSkillRepository.class),
            mock(CaregiverMapper.class),
            mock(AuditEventRecorder.class),
            mock(OutboxEventRecorder.class),
            mock(IdentityRoleClient.class),
            mock(CaregiverSuspensionRepository.class),
            mock(FileStorageService.class),
            "private-bucket",
            mock(vn.homecare.caregiver.repository.WorkHistoryRepository.class),
            mock(vn.homecare.caregiver.repository.StaffAffiliationRepository.class),
            courses,
            progress);

    @Test
    void returnsNoVerificationQueueItemsWhenThereAreNoCaregivers() {
        when(caregivers.findAll()).thenReturn(List.of());

        assertTrue(service.queue(new vn.homecare.caregiver.dto.request.VerificationQueueRequest(null, null, 0, 20))
                .isEmpty());
    }

    @Test
    void requiresCompletedCurrentCourseVersionBeforePartnerReview() {
        UUID caregiverId = UUID.randomUUID();
        TrainingCourse current = new TrainingCourse();
        current.setCourseCode("SAFETY");
        current.setCourseVersion(2);
        when(courses.findByActiveTrueOrderByCourseCodeAscCourseVersionDesc()).thenReturn(List.of(current));
        when(progress.findByCaregiverIdAndCourseCodeAndCourseVersion(caregiverId, "SAFETY", 2))
                .thenReturn(Optional.empty());

        assertFalse(service.hasCompletedActiveTraining(caregiverId));

        TrainingProgress completed = new TrainingProgress();
        completed.setCompletedAt(Instant.now());
        when(progress.findByCaregiverIdAndCourseCodeAndCourseVersion(caregiverId, "SAFETY", 2))
                .thenReturn(Optional.of(completed));

        assertTrue(service.hasCompletedActiveTraining(caregiverId));
    }

    @Test
    void refusesApprovalWhenNoTrainingCourseIsActive() {
        when(courses.findByActiveTrueOrderByCourseCodeAscCourseVersionDesc()).thenReturn(List.of());

        assertFalse(service.hasCompletedActiveTraining(UUID.randomUUID()));
    }
}
