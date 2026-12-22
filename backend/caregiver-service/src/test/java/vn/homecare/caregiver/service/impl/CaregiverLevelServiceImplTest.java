package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.repository.WorkHistoryRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

class CaregiverLevelServiceImplTest {

    private final CaregiverRepository caregiverRepository = mock(CaregiverRepository.class);
    private final WorkHistoryRepository workHistoryRepository = mock(WorkHistoryRepository.class);
    private final VerificationDocumentRepository documentRepository = mock(VerificationDocumentRepository.class);
    private final AuditEventRecorder audit = mock(AuditEventRecorder.class);
    private final CaregiverLevelServiceImpl service =
            new CaregiverLevelServiceImpl(caregiverRepository, workHistoryRepository, documentRepository, audit);

    @Test
    void rejectsOutOfRangeReviewScoreWithoutLoadingCaregiver() {
        BusinessException exception =
                assertThrows(BusinessException.class, () -> service.recordReview(UUID.randomUUID(), 5.1));

        assertEquals("REVIEW_SCORE_INVALID", exception.getErrorCode());
        verifyNoInteractions(caregiverRepository, workHistoryRepository, documentRepository, audit);
    }
}
