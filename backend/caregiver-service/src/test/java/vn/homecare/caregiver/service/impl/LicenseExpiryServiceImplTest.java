package vn.homecare.caregiver.service.impl;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.PartnerOrgStatus;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.storage.FileStorageService;

class LicenseExpiryServiceImplTest {
    private final VerificationDocumentRepository documents = mock(VerificationDocumentRepository.class);
    private final PartnerOrganizationRepository partners = mock(PartnerOrganizationRepository.class);
    private final OutboxEventRecorder outbox = mock(OutboxEventRecorder.class);
    private final LicenseExpiryServiceImpl service = new LicenseExpiryServiceImpl(
            documents,
            mock(CaregiverRepository.class),
            outbox,
            mock(AuditEventRecorder.class),
            mock(IdentityRoleClient.class),
            partners,
            mock(CaregiverSuspensionRepository.class),
            mock(FileStorageService.class),
            "private-bucket");

    @Test
    void emitsNoRemindersWhenNoLicenseIsNearExpiry() {
        when(documents.findByStatusAndExpiresAtLessThanEqualAndExpiresAtGreaterThanEqual(
                        org.mockito.ArgumentMatchers.eq(DocumentStatus.VERIFIED),
                        org.mockito.ArgumentMatchers.any(LocalDate.class),
                        org.mockito.ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(List.of());
        when(partners.findByStatusAndLicenseExpiresAt(
                        org.mockito.ArgumentMatchers.eq(PartnerOrgStatus.ACTIVE),
                        org.mockito.ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(List.of());
        when(partners.findByStatusAndLicenseExpiresAtBefore(
                        org.mockito.ArgumentMatchers.eq(PartnerOrgStatus.ACTIVE),
                        org.mockito.ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(List.of());

        service.processDailyExpiryReminders();

        verify(documents, org.mockito.Mockito.times(3))
                .findByStatusAndExpiresAtLessThanEqualAndExpiresAtGreaterThanEqual(
                        org.mockito.ArgumentMatchers.eq(DocumentStatus.VERIFIED),
                        org.mockito.ArgumentMatchers.any(LocalDate.class),
                        org.mockito.ArgumentMatchers.any(LocalDate.class));
        verifyNoInteractions(outbox);
    }
}
