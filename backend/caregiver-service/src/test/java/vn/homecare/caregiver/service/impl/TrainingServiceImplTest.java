package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.TrainingCourseRepository;
import vn.homecare.caregiver.repository.TrainingProgressRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

class TrainingServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final TrainingCourseRepository courses = mock(TrainingCourseRepository.class);
    private final TrainingServiceImpl service = new TrainingServiceImpl(
            caregivers,
            courses,
            mock(TrainingProgressRepository.class),
            mock(VerificationCheckRepository.class),
            JsonMapper.builder().build(),
            mock(AuditEventRecorder.class));

    @Test
    void refusesCourseAccessWhenAccountHasNoCaregiverProfile() {
        UUID accountId = UUID.randomUUID();
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.empty());

        BusinessException error = assertThrows(BusinessException.class, () -> service.course(accountId, "SAFE-01"));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        assertEquals("CAREGIVER_PROFILE_NOT_FOUND", error.getErrorCode());
        verifyNoInteractions(courses);
    }
}
