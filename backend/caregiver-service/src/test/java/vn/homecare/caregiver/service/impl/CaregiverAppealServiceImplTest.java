package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import vn.homecare.caregiver.dto.request.DecideCaregiverAppealRequest;
import vn.homecare.caregiver.dto.request.SubmitCaregiverAppealRequest;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverAppeal;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverSuspension;
import vn.homecare.caregiver.repository.CaregiverAppealRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.service.VerificationService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

class CaregiverAppealServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final CaregiverAppealRepository appeals = mock(CaregiverAppealRepository.class);
    private final CaregiverSuspensionRepository suspensions = mock(CaregiverSuspensionRepository.class);
    private final VerificationService verification = mock(VerificationService.class);
    private final CaregiverAppealServiceImpl service = new CaregiverAppealServiceImpl(
            caregivers, suspensions, appeals, mock(AuditEventRecorder.class), verification);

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

    @Test
    void approvedAppealRequiresPartnerReapprovalBeforeRoleIsRestored() {
        UUID caregiverId = UUID.randomUUID();
        UUID suspensionId = UUID.randomUUID();
        UUID appealId = UUID.randomUUID();
        CaregiverAppeal appeal = new CaregiverAppeal();
        appeal.setId(appealId);
        appeal.setCaregiverId(caregiverId);
        appeal.setSuspensionId(suspensionId);
        CaregiverSuspension suspension = new CaregiverSuspension();
        suspension.setDecidedBy(UUID.randomUUID());
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setStatus(CaregiverStatus.SUSPENDED);
        when(appeals.findById(appealId)).thenReturn(Optional.of(appeal));
        when(suspensions.findById(suspensionId)).thenReturn(Optional.of(suspension));
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(appeals.save(appeal)).thenReturn(appeal);

        service.decide(appealId, UUID.randomUUID(), new DecideCaregiverAppealRequest(true, "Chấp nhận"));

        verify(verification).queuePartnerReapproval(caregiverId);
        assertEquals("APPROVED", appeal.getStatus());
    }
}
