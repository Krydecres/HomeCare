package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.mapper.CaregiverMapper;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.storage.FileStorageService;

class VerificationServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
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
            mock(vn.homecare.caregiver.repository.StaffAffiliationRepository.class));

    @Test
    void returnsNoVerificationQueueItemsWhenThereAreNoCaregivers() {
        when(caregivers.findAll()).thenReturn(List.of());

        assertTrue(service.queue(new vn.homecare.caregiver.dto.request.VerificationQueueRequest(null, null, 0, 20))
                .isEmpty());
    }
}
