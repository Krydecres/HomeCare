package vn.homecare.customer.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.customer.dto.request.RecordRecipientConsentRequest;
import vn.homecare.customer.dto.response.RecipientConsentResponse;
import vn.homecare.customer.entity.CareRecipient;
import vn.homecare.customer.entity.CognitiveStatus;
import vn.homecare.customer.entity.GuardianRole;
import vn.homecare.customer.entity.RecipientConsent;
import vn.homecare.customer.entity.RecipientConsentType;
import vn.homecare.customer.entity.RecipientType;
import vn.homecare.customer.mapper.CareRecipientMapper;
import vn.homecare.customer.repository.RecipientConsentRepository;
import vn.homecare.customer.security.CustomerActorResolver;
import vn.homecare.customer.service.CareRecipientService;
import vn.homecare.customer.service.RecipientConsentService;

@Service
public class RecipientConsentServiceImpl implements RecipientConsentService {

    private final CareRecipientService careRecipientService;
    private final RecipientConsentRepository recipientConsentRepository;
    private final CareRecipientMapper careRecipientMapper;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public RecipientConsentServiceImpl(
            CareRecipientService careRecipientService,
            RecipientConsentRepository recipientConsentRepository,
            CareRecipientMapper careRecipientMapper,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.careRecipientService = careRecipientService;
        this.recipientConsentRepository = recipientConsentRepository;
        this.careRecipientMapper = careRecipientMapper;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecipientConsentResponse> listConsents(Jwt jwt, UUID careRecipientId) {
        careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.VIEWER);
        return recipientConsentRepository.findByCareRecipientIdOrderByGivenAtDesc(careRecipientId).stream()
                .map(careRecipientMapper::toConsentResponse)
                .toList();
    }

    @Override
    @Transactional
    public RecipientConsentResponse recordConsent(
            Jwt jwt, UUID careRecipientId, RecordRecipientConsentRequest request) {
        CareRecipient recipient =
                careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.MANAGER);

        boolean requiresGuardianAttestation = recipient.getRecipientType() == RecipientType.NEWBORN
                || recipient.getCognitiveStatus() != CognitiveStatus.ALERT;
        if (requiresGuardianAttestation
                && "GUARDIAN_ATTESTATION".equals(request.method())
                && !Boolean.TRUE.equals(request.guardianAttestation())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "GUARDIAN_ATTESTATION_REQUIRED",
                    "Người được chăm sóc là trẻ sơ sinh hoặc suy giảm nhận thức cần người giám hộ xác nhận cam kết (US-02-007).");
        }

        RecipientConsent consent = new RecipientConsent();
        consent.setCareRecipientId(careRecipientId);
        consent.setConsentType(RecipientConsentType.valueOf(request.consentType()));
        consent.setGranted(request.granted() == null || request.granted());
        consent.setMethod(request.method());
        consent.setGuardianAttestation(Boolean.TRUE.equals(request.guardianAttestation()));
        consent.setGuardianRelationship(request.guardianRelationship());
        consent.setPolicyVersion(
                request.policyVersion() == null || request.policyVersion().isBlank()
                        ? "2026.11"
                        : request.policyVersion().trim());
        consent.setGivenBy(CustomerActorResolver.accountId(jwt));
        consent.setDocumentKey(request.documentKey());
        consent.setGivenAt(Instant.now(clock));

        RecipientConsent saved = recipientConsentRepository.save(consent);
        auditEventRecorder.record(
                "RECIPIENT_CONSENT_RECORDED",
                "CareRecipient",
                careRecipientId,
                saved.getConsentType().name() + ":" + saved.isGranted());
        return careRecipientMapper.toConsentResponse(saved);
    }
}
