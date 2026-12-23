package vn.homecare.caregiver.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.dto.request.ApproveStaffRequest;
import vn.homecare.caregiver.dto.request.PartnerApplicationSearchRequest;
import vn.homecare.caregiver.dto.request.RejectStaffRequest;
import vn.homecare.caregiver.dto.response.PartnerApplicationResponse;
import vn.homecare.caregiver.dto.response.StaffAffiliationResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.PartnerApprovalVote;
import vn.homecare.caregiver.entity.PartnerOrgStatus;
import vn.homecare.caregiver.entity.PartnerOrganization;
import vn.homecare.caregiver.entity.StaffAffiliation;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.PartnerApprovalVoteRepository;
import vn.homecare.caregiver.repository.PartnerApproverRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.StaffAffiliationRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@Service
public class PartnerApprovalServiceImpl implements vn.homecare.caregiver.service.PartnerApprovalService {
    private final CaregiverRepository caregiverRepository;
    private final PartnerOrganizationRepository partnerRepository;
    private final PartnerApproverRepository approverRepository;
    private final StaffAffiliationRepository affiliationRepository;
    private final PartnerApprovalVoteRepository approvalVoteRepository;
    private final IdentityRoleClient identityRoleClient;
    private final AuditEventRecorder audit;
    private final OutboxEventRecorder outbox;

    public PartnerApprovalServiceImpl(
            CaregiverRepository caregiverRepository,
            PartnerOrganizationRepository partnerRepository,
            PartnerApproverRepository approverRepository,
            StaffAffiliationRepository affiliationRepository,
            PartnerApprovalVoteRepository approvalVoteRepository,
            IdentityRoleClient identityRoleClient,
            AuditEventRecorder audit,
            OutboxEventRecorder outbox) {
        this.caregiverRepository = caregiverRepository;
        this.partnerRepository = partnerRepository;
        this.approverRepository = approverRepository;
        this.affiliationRepository = affiliationRepository;
        this.approvalVoteRepository = approvalVoteRepository;
        this.identityRoleClient = identityRoleClient;
        this.audit = audit;
        this.outbox = outbox;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PartnerApplicationResponse> applications(UUID partnerOrgId, PartnerApplicationSearchRequest request) {
        requireActivePartner(partnerOrgId);
        int page = Math.max(0, request.page()), size = Math.min(Math.max(request.size(), 1), 100);
        return caregiverRepository.findAll().stream()
                .filter(c -> partnerOrgId.equals(c.getPartnerOrgId()))
                .filter(c -> c.getStatus() == CaregiverStatus.AWAITING_PARTNER_APPROVAL)
                .skip((long) page * size)
                .limit(size)
                .map(c -> new PartnerApplicationResponse(
                        c.getId(),
                        maskName(c.getFullName()),
                        c.getCaregiverType().name(),
                        c.getTitle(),
                        c.getStatus().name(),
                        c.getCreatedAt(),
                        partnerOrgId))
                .toList();
    }

    @Override
    @Transactional
    public StaffAffiliationResponse approve(
            UUID partnerOrgId, UUID approverId, UUID caregiverId, ApproveStaffRequest request) {
        PartnerOrganization partner = requireActivePartner(partnerOrgId);
        requireApprover(partnerOrgId, approverId);
        Caregiver caregiver = requireCaregiver(caregiverId);
        if (caregiver.getStatus() != CaregiverStatus.AWAITING_PARTNER_APPROVAL
                || !partnerOrgId.equals(caregiver.getPartnerOrgId()))
            throw new BusinessException(
                    HttpStatus.NOT_FOUND,
                    "PARTNER_APPLICATION_NOT_FOUND",
                    "Không tìm thấy hồ sơ chờ duyệt của cơ sở này.");
        if (caregiver.getAccountId().equals(approverId))
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "SELF_REVIEW_FORBIDDEN", "Không được tự duyệt hồ sơ của mình.");
        StaffAffiliation affiliation = affiliationRepository
                .findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiverId, "PENDING")
                .filter(application -> partnerOrgId.equals(application.getPartnerOrgId()))
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT,
                        "PARTNER_APPLICATION_NOT_FOUND",
                        "Không có lượt hồ sơ đang chờ duyệt tại cơ sở này."));
        UUID applicationId = affiliation.getId();
        boolean alreadyVoted = approvalVoteRepository.existsByTargetTypeAndTargetIdAndApproverId(
                "STAFF_APPLICATION", applicationId, approverId);
        long priorApprovals = approvalVoteRepository.countByTargetTypeAndTargetIdAndVote(
                "STAFF_APPLICATION", applicationId, "APPROVE");
        if (alreadyVoted && priorApprovals < 2)
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "PARTNER_APPROVAL_ALREADY_RECORDED",
                    "Bạn đã ghi nhận quyết định cho hồ sơ này; cần người duyệt thứ hai.");
        if (!alreadyVoted) {
            PartnerApprovalVote vote = new PartnerApprovalVote();
            vote.setPartnerOrgId(partnerOrgId);
            vote.setTargetType("STAFF_APPLICATION");
            vote.setTargetId(applicationId);
            vote.setApproverId(approverId);
            vote.setVote("APPROVE");
            vote.setNote(request.assessmentNote());
            vote.setVotedAt(Instant.now());
            approvalVoteRepository.save(vote);
            priorApprovals++;
        }
        if (priorApprovals < 2) {
            audit.record(
                    "PARTNER_STAFF_FIRST_APPROVAL_RECORDED",
                    "Caregiver",
                    caregiverId,
                    "Waiting for a second distinct approver");
            return new StaffAffiliationResponse(
                    applicationId,
                    caregiverId,
                    partnerOrgId,
                    "SECOND_APPROVAL_REQUIRED",
                    approverId,
                    Instant.now(),
                    null,
                    request.assessmentNote());
        }
        affiliation.setStatus("ACTIVE");
        affiliation.setApprovedBy(approverId);
        affiliation.setApprovedAt(Instant.now());
        affiliation.setAssessmentNote(request.assessmentNote());
        StaffAffiliation saved = affiliationRepository.save(affiliation);
        caregiver.setStatus(CaregiverStatus.ACTIVE);
        caregiverRepository.save(caregiver);
        // Role grant is only reachable after the partner-org approval decision (R-35).
        identityRoleClient.grantRole(
                caregiver.getAccountId(),
                Map.of("role", "CAREGIVER", "partnerOrgId", partner.getId(), "decidedBy", approverId));
        outbox.record(
                "Caregiver",
                caregiverId,
                "caregiver.verified",
                Map.of(
                        "caregiverId",
                        caregiverId,
                        "partnerOrgId",
                        partnerOrgId,
                        "verifiedAt",
                        Instant.now().toString()));
        audit.record("PARTNER_APPROVED_CAREGIVER", "Caregiver", caregiverId, request.assessmentNote());
        return new StaffAffiliationResponse(
                saved.getId(),
                caregiverId,
                partnerOrgId,
                saved.getStatus(),
                approverId,
                saved.getApprovedAt(),
                null,
                saved.getAssessmentNote());
    }

    @Override
    @Transactional
    public PartnerApplicationResponse reject(
            UUID partnerOrgId, UUID approverId, UUID caregiverId, RejectStaffRequest request) {
        requireActivePartner(partnerOrgId);
        requireApprover(partnerOrgId, approverId);
        Caregiver caregiver = requireCaregiver(caregiverId);
        if (caregiver.getStatus() != CaregiverStatus.AWAITING_PARTNER_APPROVAL
                || !partnerOrgId.equals(caregiver.getPartnerOrgId()))
            throw new BusinessException(
                    HttpStatus.NOT_FOUND,
                    "PARTNER_APPLICATION_NOT_FOUND",
                    "Không tìm thấy hồ sơ chờ duyệt của cơ sở này.");
        if (caregiver.getAccountId().equals(approverId))
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "SELF_REVIEW_FORBIDDEN", "Không được tự từ chối hồ sơ của mình.");
        affiliationRepository
                .findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiverId, "PENDING")
                .filter(application -> partnerOrgId.equals(application.getPartnerOrgId()))
                .ifPresent(application -> {
                    application.setStatus("REJECTED");
                    application.setEndedAt(Instant.now());
                    application.setEndReason("PARTNER_REJECTED");
                    affiliationRepository.save(application);
                });
        caregiver.setStatus(CaregiverStatus.NEEDS_MORE_INFORMATION);
        caregiverRepository.save(caregiver);
        audit.record("PARTNER_REJECTED_CAREGIVER", "Caregiver", caregiverId, request.reason());
        return new PartnerApplicationResponse(
                caregiverId,
                maskName(caregiver.getFullName()),
                caregiver.getCaregiverType().name(),
                caregiver.getTitle(),
                caregiver.getStatus().name(),
                caregiver.getCreatedAt(),
                partnerOrgId);
    }

    private PartnerOrganization requireActivePartner(UUID id) {
        PartnerOrganization partner = partnerRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "PARTNER_ORG_NOT_FOUND", "Không tìm thấy cơ sở đối tác."));
        if (partner.getStatus() != PartnerOrgStatus.ACTIVE)
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "PARTNER_ORG_INACTIVE", "Cơ sở đối tác hiện không hoạt động.");
        return partner;
    }

    private void requireApprover(UUID orgId, UUID accountId) {
        if (approverRepository.countByPartnerOrgIdAndActiveTrue(orgId) < 2
                || approverRepository
                        .findByPartnerOrgIdAndAccountIdAndActiveTrue(orgId, accountId)
                        .isEmpty())
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "PARTNER_APPROVER_NOT_AUTHORIZED",
                    "Tài khoản không phải người duyệt đang hoạt động của cơ sở này.");
    }

    private Caregiver requireCaregiver(UUID id) {
        return caregiverRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CAREGIVER_NOT_FOUND", "Không tìm thấy hồ sơ nhân viên."));
    }

    private static String maskName(String value) {
        return value == null ? "" : value.replaceAll("(\\s+\\S)$", " $1.");
    }
}
