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
import vn.homecare.caregiver.dto.request.PartnerApplicationSearchRequest;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.PartnerApprovalVoteRepository;
import vn.homecare.caregiver.repository.PartnerApproverRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.StaffAffiliationRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

class PartnerApprovalServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final PartnerOrganizationRepository partners = mock(PartnerOrganizationRepository.class);
    private final PartnerApprovalServiceImpl service = new PartnerApprovalServiceImpl(
            caregivers,
            partners,
            mock(PartnerApproverRepository.class),
            mock(StaffAffiliationRepository.class),
            mock(PartnerApprovalVoteRepository.class),
            mock(IdentityRoleClient.class),
            mock(AuditEventRecorder.class),
            mock(OutboxEventRecorder.class));

    @Test
    void doesNotExposeApplicationsForUnknownPartner() {
        UUID partnerId = UUID.randomUUID();
        when(partners.findById(partnerId)).thenReturn(Optional.empty());

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.applications(partnerId, new PartnerApplicationSearchRequest(null, 0, 20)));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        assertEquals("PARTNER_ORG_NOT_FOUND", error.getErrorCode());
        verifyNoInteractions(caregivers);
    }
}
