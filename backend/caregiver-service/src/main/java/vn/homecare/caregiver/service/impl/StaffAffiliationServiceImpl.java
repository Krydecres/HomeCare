package vn.homecare.caregiver.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.dto.request.AffiliationSearchRequest;
import vn.homecare.caregiver.dto.request.EndAffiliationRequest;
import vn.homecare.caregiver.dto.response.StaffAffiliationResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.PartnerOrgStatus;
import vn.homecare.caregiver.entity.PartnerOrganization;
import vn.homecare.caregiver.entity.StaffAffiliation;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.PartnerApproverRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.StaffAffiliationRepository;
import vn.homecare.caregiver.service.StaffAffiliationService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@Service
public class StaffAffiliationServiceImpl implements StaffAffiliationService {
    private final StaffAffiliationRepository affiliationRepository;
    private final CaregiverRepository caregiverRepository;
    private final PartnerOrganizationRepository partnerRepository;
    private final PartnerApproverRepository approverRepository;
    private final IdentityRoleClient identityRoleClient;
    private final AuditEventRecorder audit;
    private final OutboxEventRecorder outbox;

    public StaffAffiliationServiceImpl(
            StaffAffiliationRepository affiliationRepository,
            CaregiverRepository caregiverRepository,
            PartnerOrganizationRepository partnerRepository,
            PartnerApproverRepository approverRepository,
            IdentityRoleClient identityRoleClient,
            AuditEventRecorder audit,
            OutboxEventRecorder outbox) {
        this.affiliationRepository = affiliationRepository;
        this.caregiverRepository = caregiverRepository;
        this.partnerRepository = partnerRepository;
        this.approverRepository = approverRepository;
        this.identityRoleClient = identityRoleClient;
        this.audit = audit;
        this.outbox = outbox;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffAffiliationResponse> list(UUID partnerOrgId, AffiliationSearchRequest request) {
        requirePartner(partnerOrgId);
        int page = Math.max(0, request.page()), size = Math.min(Math.max(request.size(), 1), 100);
        return affiliationRepository.findByPartnerOrgIdOrderByCreatedAtDesc(partnerOrgId).stream()
                .filter(a -> request.status() == null || a.getStatus().equalsIgnoreCase(request.status()))
                .skip((long) page * size)
                .limit(size)
                .map(StaffAffiliationServiceImpl::response)
                .toList();
    }

    @Override
    @Transactional
    public StaffAffiliationResponse end(
            UUID partnerOrgId, UUID actorId, UUID affiliationId, EndAffiliationRequest request) {
        requirePartner(partnerOrgId);
        if (approverRepository
                .findByPartnerOrgIdAndAccountIdAndActiveTrue(partnerOrgId, actorId)
                .isEmpty())
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "PARTNER_APPROVER_NOT_AUTHORIZED",
                    "Chỉ người duyệt của cơ sở mới được chấm dứt liên kết.");
        if (!request.confirmFutureShiftImpact())
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "FUTURE_SHIFTS_CONFIRMATION_REQUIRED",
                    "Cần xác nhận việc chuyển các ca sắp tới trước khi chấm dứt liên kết.");
        StaffAffiliation affiliation =
                affiliationRepository.findById(affiliationId).orElseThrow(() -> notFound("AFFILIATION_NOT_FOUND"));
        if (!partnerOrgId.equals(affiliation.getPartnerOrgId()) || !"ACTIVE".equals(affiliation.getStatus()))
            throw notFound("AFFILIATION_NOT_FOUND");
        Caregiver caregiver = caregiverRepository
                .findById(affiliation.getCaregiverId())
                .orElseThrow(() -> notFound("CAREGIVER_NOT_FOUND"));
        affiliation.setStatus("ENDED");
        affiliation.setEndedAt(Instant.now());
        affiliation.setEndReason(request.reason());
        affiliationRepository.save(affiliation);
        caregiver.setPartnerOrgId(null);
        caregiver.setStatus(CaregiverStatus.SUSPENDED);
        caregiverRepository.save(caregiver);
        identityRoleClient.revokeRole(caregiver.getAccountId(), "CAREGIVER", request.reason());
        outbox.record(
                "Caregiver",
                caregiver.getId(),
                "caregiver.suspended",
                Map.of(
                        "caregiverId",
                        caregiver.getId(),
                        "reasonCode",
                        "AFFILIATION_ENDED",
                        "partnerOrgId",
                        partnerOrgId));
        audit.record("STAFF_AFFILIATION_ENDED", "Caregiver", caregiver.getId(), request.reason());
        return response(affiliation);
    }

    private PartnerOrganization requirePartner(UUID id) {
        PartnerOrganization p = partnerRepository.findById(id).orElseThrow(() -> notFound("PARTNER_ORG_NOT_FOUND"));
        if (p.getStatus() != PartnerOrgStatus.ACTIVE)
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "PARTNER_ORG_INACTIVE", "Cơ sở đối tác hiện không hoạt động.");
        return p;
    }

    private static StaffAffiliationResponse response(StaffAffiliation a) {
        return new StaffAffiliationResponse(
                a.getId(),
                a.getCaregiverId(),
                a.getPartnerOrgId(),
                a.getStatus(),
                a.getApprovedBy(),
                a.getApprovedAt(),
                a.getEndedAt(),
                a.getAssessmentNote());
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(HttpStatus.NOT_FOUND, code, "Không tìm thấy liên kết nhân viên.");
    }
}
