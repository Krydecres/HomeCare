package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.dto.request.ChangePartnerStatusRequest;
import vn.homecare.caregiver.dto.request.CreatePartnerOrgRequest;
import vn.homecare.caregiver.entity.PartnerOrganization;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.PartnerApproverRepository;
import vn.homecare.caregiver.repository.PartnerContractRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.StaffAffiliationRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

class PartnerOrganizationServiceImplTest {
    private PartnerOrganizationRepository partnerRepository;
    private PartnerApproverRepository approverRepository;
    private CaregiverRepository caregiverRepository;
    private StaffAffiliationRepository affiliationRepository;
    private AuditEventRecorder audit;
    private PartnerOrganizationServiceImpl service;

    @BeforeEach
    void setUp() {
        partnerRepository = mock(PartnerOrganizationRepository.class);
        approverRepository = mock(PartnerApproverRepository.class);
        caregiverRepository = mock(CaregiverRepository.class);
        affiliationRepository = mock(StaffAffiliationRepository.class);
        audit = mock(AuditEventRecorder.class);
        service = new PartnerOrganizationServiceImpl(
                partnerRepository,
                mock(PartnerContractRepository.class),
                approverRepository,
                caregiverRepository,
                affiliationRepository,
                mock(vn.homecare.caregiver.repository.VerificationCheckRepository.class),
                mock(vn.homecare.caregiver.repository.CaregiverSuspensionRepository.class),
                audit,
                mock(OutboxEventRecorder.class));
    }

    @Test
    void createRejectsDuplicateTaxCode() {
        when(partnerRepository.findByTaxCode("0101234567")).thenReturn(Optional.of(new PartnerOrganization()));
        var request = new CreatePartnerOrgRequest(
                "Bệnh viện A", "0101234567", null, null, null, "Hà Nội", null, null, null, null, null);

        BusinessException error =
                assertThrows(BusinessException.class, () -> service.create(UUID.randomUUID(), request));

        assertEquals("PARTNER_TAX_CODE_DUPLICATE", error.getErrorCode());
        verify(partnerRepository).findByTaxCode("0101234567");
    }

    @Test
    void changeStatusCannotActivateWithoutValidLicense() {
        UUID partnerId = UUID.randomUUID();
        when(partnerRepository.findById(partnerId)).thenReturn(Optional.of(new PartnerOrganization()));

        BusinessException error = assertThrows(
                BusinessException.class,
                () -> service.changeStatus(
                        UUID.randomUUID(), partnerId, new ChangePartnerStatusRequest("ACTIVE", "Đủ hồ sơ")));

        assertEquals("PARTNER_LICENSE_INVALID", error.getErrorCode());
    }

    @Test
    void suspendingPartnerFlagsOnlyApprovalsWithinLastSevenDaysForReview() {
        UUID partnerId = UUID.randomUUID();
        PartnerOrganization org = new PartnerOrganization();
        org.setId(partnerId);
        org.setStatus(vn.homecare.caregiver.entity.PartnerOrgStatus.ACTIVE);
        when(partnerRepository.findById(partnerId)).thenReturn(Optional.of(org));
        when(partnerRepository.save(org)).thenReturn(org);

        UUID recentCaregiverId = UUID.randomUUID();
        vn.homecare.caregiver.entity.StaffAffiliation recent = new vn.homecare.caregiver.entity.StaffAffiliation();
        recent.setCaregiverId(recentCaregiverId);
        recent.setPartnerOrgId(partnerId);
        recent.setStatus("ACTIVE");
        recent.setApprovedAt(java.time.Instant.now().minus(java.time.Duration.ofDays(3)));

        UUID oldCaregiverId = UUID.randomUUID();
        vn.homecare.caregiver.entity.StaffAffiliation old = new vn.homecare.caregiver.entity.StaffAffiliation();
        old.setCaregiverId(oldCaregiverId);
        old.setPartnerOrgId(partnerId);
        old.setStatus("ACTIVE");
        old.setApprovedAt(java.time.Instant.now().minus(java.time.Duration.ofDays(10)));

        vn.homecare.caregiver.entity.Caregiver recentCaregiver = new vn.homecare.caregiver.entity.Caregiver();
        recentCaregiver.setId(recentCaregiverId);
        recentCaregiver.setStatus(vn.homecare.caregiver.entity.CaregiverStatus.ACTIVE);

        when(affiliationRepository.findByPartnerOrgIdAndStatusOrderByCreatedAtDesc(partnerId, "ACTIVE"))
                .thenReturn(java.util.List.of(recent, old));
        when(caregiverRepository.findById(recentCaregiverId)).thenReturn(Optional.of(recentCaregiver));

        service.changeStatus(UUID.randomUUID(), partnerId, new ChangePartnerStatusRequest("SUSPENDED", "Nghi ngờ"));

        assertEquals("PENDING", recent.getStatus());
        assertEquals(
                vn.homecare.caregiver.entity.CaregiverStatus.AWAITING_PARTNER_APPROVAL, recentCaregiver.getStatus());
        assertEquals("ACTIVE", old.getStatus());
        verify(audit).record("PARTNER_APPROVALS_FLAGGED_FOR_REVIEW", "PartnerOrganization", partnerId, "Count=1");
    }
}
