package vn.homecare.caregiver.service.impl;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.PartnerOrgStatus;
import vn.homecare.caregiver.entity.VerificationDocument;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.storage.FileStorageService;

class LicenseExpiryServiceImplTest {
    private final VerificationDocumentRepository documents = mock(VerificationDocumentRepository.class);
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final PartnerOrganizationRepository partners = mock(PartnerOrganizationRepository.class);
    private final OutboxEventRecorder outbox = mock(OutboxEventRecorder.class);
    private final FileStorageService fileStorage = mock(FileStorageService.class);
    private final LicenseExpiryServiceImpl service = new LicenseExpiryServiceImpl(
            documents,
            caregivers,
            outbox,
            mock(AuditEventRecorder.class),
            mock(IdentityRoleClient.class),
            partners,
            mock(CaregiverSuspensionRepository.class),
            fileStorage,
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

    @Test
    void reminderIncludesAccountIdForNotificationDelivery() {
        UUID caregiverId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        VerificationDocument document = new VerificationDocument();
        document.setId(UUID.randomUUID());
        document.setCaregiverId(caregiverId);
        document.setDocumentType(DocumentType.CRIMINAL_RECORD);
        Caregiver caregiver = new Caregiver();
        caregiver.setId(caregiverId);
        caregiver.setAccountId(accountId);
        when(caregivers.findById(caregiverId)).thenReturn(Optional.of(caregiver));
        when(documents.findByStatusAndExpiresAtLessThanEqualAndExpiresAtGreaterThanEqual(
                        org.mockito.ArgumentMatchers.eq(DocumentStatus.VERIFIED),
                        org.mockito.ArgumentMatchers.any(LocalDate.class),
                        org.mockito.ArgumentMatchers.any(LocalDate.class)))
                .thenAnswer(invocation -> {
                    LocalDate day = invocation.getArgument(1);
                    return day.equals(LocalDate.now().plusDays(30)) ? List.of(document) : List.of();
                });
        service.processDailyExpiryReminders();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> payload = ArgumentCaptor.forClass(Map.class);
        verify(outbox)
                .record(
                        org.mockito.ArgumentMatchers.eq("VerificationDocument"),
                        org.mockito.ArgumentMatchers.eq(document.getId()),
                        org.mockito.ArgumentMatchers.eq("caregiver.license-expiring"),
                        payload.capture());
        org.assertj.core.api.Assertions.assertThat(payload.getValue())
                .containsEntry("caregiverId", caregiverId)
                .containsEntry("caregiverAccountId", accountId)
                .containsEntry("daysRemaining", 30);
    }

    @Test
    void purgesApprovedHealthCertificateImageAfterNinetyDays() {
        VerificationDocument document = new VerificationDocument();
        document.setId(UUID.randomUUID());
        document.setDocumentType(DocumentType.HEALTH_CERTIFICATE);
        document.setFileKey("private/health-certificate");
        document.setDocumentNumber("sensitive-number");
        when(documents.findByDocumentTypeInAndStatusAndReviewedAtBefore(
                        org.mockito.ArgumentMatchers.anyList(),
                        org.mockito.ArgumentMatchers.eq(DocumentStatus.VERIFIED),
                        org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(document));

        service.purgeExpiredSensitiveFiles();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DocumentType>> types = ArgumentCaptor.forClass(List.class);
        verify(documents)
                .findByDocumentTypeInAndStatusAndReviewedAtBefore(
                        types.capture(),
                        org.mockito.ArgumentMatchers.eq(DocumentStatus.VERIFIED),
                        org.mockito.ArgumentMatchers.any());
        org.assertj.core.api.Assertions.assertThat(types.getValue()).contains(DocumentType.HEALTH_CERTIFICATE);
        verify(fileStorage).delete("private-bucket", "private/health-certificate");
        org.assertj.core.api.Assertions.assertThat(document.getFileKey()).isEqualTo("deleted/" + document.getId());
        org.assertj.core.api.Assertions.assertThat(document.getDocumentNumber()).isNull();
        verify(documents).save(document);
    }
}
