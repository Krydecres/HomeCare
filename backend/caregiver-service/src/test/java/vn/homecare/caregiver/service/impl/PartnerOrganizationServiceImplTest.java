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
    private PartnerOrganizationServiceImpl service;

    @BeforeEach
    void setUp() {
        partnerRepository = mock(PartnerOrganizationRepository.class);
        approverRepository = mock(PartnerApproverRepository.class);
        service = new PartnerOrganizationServiceImpl(
                partnerRepository,
                mock(PartnerContractRepository.class),
                approverRepository,
                mock(CaregiverRepository.class),
                mock(StaffAffiliationRepository.class),
                mock(vn.homecare.caregiver.repository.VerificationCheckRepository.class),
                mock(vn.homecare.caregiver.repository.CaregiverSuspensionRepository.class),
                mock(AuditEventRecorder.class),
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
}
