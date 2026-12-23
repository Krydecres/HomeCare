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
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.PartnerApprovalVoteRepository;
import vn.homecare.caregiver.repository.PartnerApproverRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.RoleChangeRequestRepository;
import vn.homecare.caregiver.repository.StaffAffiliationRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

class RoleChangeServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final RoleChangeRequestRepository requests = mock(RoleChangeRequestRepository.class);
    private final RoleChangeServiceImpl service = new RoleChangeServiceImpl(
            caregivers,
            mock(PartnerOrganizationRepository.class),
            mock(PartnerApproverRepository.class),
            mock(StaffAffiliationRepository.class),
            requests,
            mock(PartnerApprovalVoteRepository.class),
            mock(IdentityRoleClient.class),
            mock(AuditEventRecorder.class),
            mock(OutboxEventRecorder.class));

    @Test
    void reportsMissingCaregiverWhenListingOwnRoleChangeRequests() {
        UUID accountId = UUID.randomUUID();
        when(caregivers.findByAccountId(accountId)).thenReturn(Optional.empty());

        BusinessException error = assertThrows(BusinessException.class, () -> service.mine(accountId));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        assertEquals("CAREGIVER_PROFILE_NOT_FOUND", error.getErrorCode());
        verifyNoInteractions(requests);
    }
}
