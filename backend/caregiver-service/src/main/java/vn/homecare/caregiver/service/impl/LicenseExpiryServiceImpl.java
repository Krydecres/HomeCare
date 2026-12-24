package vn.homecare.caregiver.service.impl;

import java.time.LocalDate;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.PartnerOrgStatus;
import vn.homecare.caregiver.entity.VerificationDocument;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.service.LicenseExpiryService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.storage.FileStorageService;

@Service
public class LicenseExpiryServiceImpl implements LicenseExpiryService {
    private final VerificationDocumentRepository documentRepository;
    private final CaregiverRepository caregiverRepository;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final IdentityRoleClient identityRoleClient;
    private final PartnerOrganizationRepository partnerRepository;
    private final CaregiverSuspensionRepository suspensionRepository;
    private final FileStorageService fileStorage;
    private final String privateBucket;

    public LicenseExpiryServiceImpl(
            VerificationDocumentRepository documentRepository,
            CaregiverRepository caregiverRepository,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            IdentityRoleClient identityRoleClient,
            PartnerOrganizationRepository partnerRepository,
            CaregiverSuspensionRepository suspensionRepository,
            FileStorageService fileStorage,
            @Value("${homecare.storage.bucket:homecare-private}") String privateBucket) {
        this.documentRepository = documentRepository;
        this.caregiverRepository = caregiverRepository;
        this.outbox = outbox;
        this.audit = audit;
        this.identityRoleClient = identityRoleClient;
        this.partnerRepository = partnerRepository;
        this.suspensionRepository = suspensionRepository;
        this.fileStorage = fileStorage;
        this.privateBucket = privateBucket;
    }

    @Override
    @Transactional
    public void processDailyExpiryReminders() {
        LocalDate today = LocalDate.now();
        for (int days : new int[] {60, 30, 7}) {
            LocalDate target = today.plusDays(days);
            for (VerificationDocument document :
                    documentRepository.findByStatusAndExpiresAtLessThanEqualAndExpiresAtGreaterThanEqual(
                            DocumentStatus.VERIFIED, target, target)) {
                var caregiver =
                        caregiverRepository.findById(document.getCaregiverId()).orElse(null);
                if (caregiver == null) continue;
                outbox.record(
                        "VerificationDocument",
                        document.getId(),
                        "caregiver.license-expiring",
                        Map.of(
                                "caregiverId",
                                document.getCaregiverId(),
                                "caregiverAccountId",
                                caregiver.getAccountId(),
                                "documentType",
                                document.getDocumentType().name(),
                                "expiresAt",
                                target.toString(),
                                "daysRemaining",
                                days));
            }
        }
        LocalDate partnerReminderDate = today.plusDays(30);
        for (var partner :
                partnerRepository.findByStatusAndLicenseExpiresAt(PartnerOrgStatus.ACTIVE, partnerReminderDate)) {
            outbox.record(
                    "PartnerOrganization",
                    partner.getId(),
                    "partner.license-expiring",
                    Map.of(
                            "partnerOrgId",
                            partner.getId(),
                            "expiresAt",
                            partnerReminderDate.toString(),
                            "daysRemaining",
                            30));
        }
        for (var partner : partnerRepository.findByStatusAndLicenseExpiresAtBefore(PartnerOrgStatus.ACTIVE, today)) {
            partner.setStatus(PartnerOrgStatus.SUSPENDED);
            partnerRepository.save(partner);
            outbox.record(
                    "PartnerOrganization",
                    partner.getId(),
                    "partner.license-expired",
                    Map.of(
                            "partnerOrgId",
                            partner.getId(),
                            "expiresAt",
                            partner.getLicenseExpiresAt().toString()));
            audit.record("PARTNER_ORG_SUSPENDED", "PartnerOrganization", partner.getId(), "PARTNER_LICENSE_EXPIRED");
        }
        for (VerificationDocument document :
                documentRepository.findByStatusAndExpiresAtBefore(DocumentStatus.VERIFIED, today)) {
            caregiverRepository.findById(document.getCaregiverId()).ifPresent(caregiver -> {
                boolean safetyDocument = document.getDocumentType()
                                == vn.homecare.caregiver.entity.DocumentType.CRIMINAL_RECORD
                        || document.getDocumentType() == vn.homecare.caregiver.entity.DocumentType.HEALTH_CERTIFICATE;
                if (document.getDocumentType() == vn.homecare.caregiver.entity.DocumentType.PRACTICE_LICENSE) {
                    outbox.record(
                            "Caregiver",
                            caregiver.getId(),
                            "caregiver.medical-license-expired",
                            Map.of(
                                    "caregiverId",
                                    caregiver.getId(),
                                    "documentType",
                                    document.getDocumentType().name(),
                                    "expiresAt",
                                    document.getExpiresAt().toString()));
                    audit.record(
                            "CAREGIVER_MEDICAL_LICENSE_EXPIRED",
                            "Caregiver",
                            caregiver.getId(),
                            "PRACTICE_LICENSE_EXPIRED");
                }
                if (safetyDocument
                        && (caregiver.getStatus() == CaregiverStatus.ACTIVE
                                || caregiver.getStatus() == CaregiverStatus.AWAITING_PARTNER_APPROVAL)) {
                    if (caregiver.getStatus() == CaregiverStatus.ACTIVE) {
                        identityRoleClient.revokeRole(
                                caregiver.getAccountId(), "CAREGIVER", "VERIFICATION_DOCUMENT_EXPIRED");
                    }
                    caregiver.setStatus(CaregiverStatus.SUSPENDED);
                    caregiverRepository.save(caregiver);
                    var suspension = new vn.homecare.caregiver.entity.CaregiverSuspension();
                    suspension.setCaregiverId(caregiver.getId());
                    suspension.setReasonCode("VERIFICATION_DOCUMENT_EXPIRED");
                    suspension.setReason(document.getDocumentType().name());
                    suspension.setPermanent(false);
                    suspension.setSuspendedAt(java.time.Instant.now());
                    suspensionRepository.save(suspension);
                    outbox.record(
                            "Caregiver",
                            caregiver.getId(),
                            "caregiver.suspended",
                            Map.of(
                                    "caregiverId",
                                    caregiver.getId(),
                                    "reasonCode",
                                    "VERIFICATION_DOCUMENT_EXPIRED",
                                    "permanent",
                                    false,
                                    "documentType",
                                    document.getDocumentType().name()));
                    audit.record(
                            "CAREGIVER_SUSPENDED", "Caregiver", caregiver.getId(), "VERIFICATION_DOCUMENT_EXPIRED");
                }
                document.setStatus(DocumentStatus.EXPIRED);
                documentRepository.save(document);
            });
        }
    }

    @Override
    @Transactional
    public void purgeExpiredSensitiveFiles() {
        var cutoff = java.time.Instant.now().minus(java.time.Duration.ofDays(90));
        var types = java.util.List.of(
                vn.homecare.caregiver.entity.DocumentType.IDENTITY_FRONT,
                vn.homecare.caregiver.entity.DocumentType.IDENTITY_BACK,
                vn.homecare.caregiver.entity.DocumentType.SELFIE,
                vn.homecare.caregiver.entity.DocumentType.CRIMINAL_RECORD,
                vn.homecare.caregiver.entity.DocumentType.HEALTH_CERTIFICATE);
        for (VerificationDocument document : documentRepository.findByDocumentTypeInAndStatusAndReviewedAtBefore(
                types, DocumentStatus.VERIFIED, cutoff)) {
            String oldKey = document.getFileKey();
            fileStorage.delete(privateBucket, oldKey);
            document.setFileKey("deleted/" + document.getId());
            if (document.getDocumentType() == vn.homecare.caregiver.entity.DocumentType.CRIMINAL_RECORD
                    || document.getDocumentType() == vn.homecare.caregiver.entity.DocumentType.HEALTH_CERTIFICATE) {
                document.setDocumentNumber(null);
            }
            documentRepository.save(document);
            audit.record(
                    "CAREGIVER_VERIFICATION_FILE_PURGED",
                    "VerificationDocument",
                    document.getId(),
                    "90-day retention elapsed");
        }
    }
}
