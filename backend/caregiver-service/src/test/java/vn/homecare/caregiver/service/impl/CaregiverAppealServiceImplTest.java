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
import vn.homecare.caregiver.dto.request.SubmitCaregiverAppealRequest;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.repository.CaregiverAppealRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

class CaregiverAppealServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final CaregiverAppealRepository appeals = mock(CaregiverAppealRepository.class);
    private final CaregiverAppealServiceImpl service = new CaregiverAppealServiceImpl(
            caregivers, mock(CaregiverSuspensionRepository.class), appeals, mock(AuditEventRecorder.class));

    @Test
    void onlySuspendedOrRevokedCaregiversCanAppeal() {
        UUID accountId = UUID.randomUUID();
        Caregiver caregiver = new Caregiver();
        caregiver.setId(UUID.randomUUID());
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.of(caregiver));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.submit(accountId, new SubmitCaregiverAppealRequest("reason", null)));

        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        assertEquals("CAREGIVER_NOT_SUSPENDED", error.getErrorCode());
        verifyNoInteractions(appeals);
    }
}
