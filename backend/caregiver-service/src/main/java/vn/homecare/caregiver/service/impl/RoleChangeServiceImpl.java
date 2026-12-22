package vn.homecare.caregiver.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.client.IdentityRoleClient;
import vn.homecare.caregiver.dto.request.CreateRoleChangeRequest;
import vn.homecare.caregiver.dto.request.DecideRoleChangeRequest;
import vn.homecare.caregiver.dto.response.RoleChangeRequestResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverType;
import vn.homecare.caregiver.entity.PartnerApprovalVote;
import vn.homecare.caregiver.entity.PartnerOrgStatus;
import vn.homecare.caregiver.entity.PartnerOrganization;
import vn.homecare.caregiver.entity.RoleChangeRequest;
import vn.homecare.caregiver.entity.StaffAffiliation;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.PartnerApprovalVoteRepository;
import vn.homecare.caregiver.repository.PartnerApproverRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.RoleChangeRequestRepository;
import vn.homecare.caregiver.repository.StaffAffiliationRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@Service
public class RoleChangeServiceImpl implements vn.homecare.caregiver.service.RoleChangeService {
    private static final List<String> OPEN = List.of("PENDING", "PRELIMINARY_APPROVED", "AWAITING_PARTNER_APPROVAL");
    private final CaregiverRepository caregiverRepository;
    private final PartnerOrganizationRepository partnerRepository;
    private final PartnerApproverRepository approverRepository;
    private final StaffAffiliationRepository affiliationRepository;
    private final RoleChangeRequestRepository requestRepository;
    private final PartnerApprovalVoteRepository approvalVoteRepository;
    private final IdentityRoleClient identityRoleClient;
    private final AuditEventRecorder audit;
    private final OutboxEventRecorder outbox;

    public RoleChangeServiceImpl(
            CaregiverRepository caregiverRepository,
            PartnerOrganizationRepository partnerRepository,
            PartnerApproverRepository approverRepository,
            StaffAffiliationRepository affiliationRepository,
            RoleChangeRequestRepository requestRepository,
            PartnerApprovalVoteRepository approvalVoteRepository,
            IdentityRoleClient identityRoleClient,
            AuditEventRecorder audit,
            OutboxEventRecorder outbox) {
        this.caregiverRepository = caregiverRepository;
        this.partnerRepository = partnerRepository;
        this.approverRepository = approverRepository;
        this.affiliationRepository = affiliationRepository;
        this.requestRepository = requestRepository;
        this.identityRoleClient = identityRoleClient;
        this.approvalVoteRepository = approvalVoteRepository;
        this.audit = audit;
        this.outbox = outbox;
    }

    @Override
    @Transactional
    public RoleChangeRequestResponse create(UUID accountId, CreateRoleChangeRequest request) {
        Caregiver caregiver = caregiverRepository
                .findByAccountId(accountId)
                .orElseThrow(() -> notFound("CAREGIVER_PROFILE_NOT_FOUND"));
        if (requestRepository
                .findFirstByCaregiverIdAndStatusIn(caregiver.getId(), OPEN)
                .isPresent())
            throw new BusinessException(
                    HttpStatus.CONFLICT, "ROLE_CHANGE_ALREADY_PENDING", "Đã có một yêu cầu đang chờ xử lý.");
        String type = request.changeType().trim().toUpperCase(java.util.Locale.ROOT);
        if (!List.of("CHANGE_ROLE", "TRANSFER", "LEAVE").contains(type))
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "ROLE_CHANGE_TYPE_INVALID", "Loại yêu cầu không hợp lệ.");
        UUID targetOrgId =
                request.targetPartnerOrgId() == null ? caregiver.getPartnerOrgId() : request.targetPartnerOrgId();
        if (targetOrgId == null)
            throw new BusinessException(
                    HttpStatus.CONFLICT, "PARTNER_ORG_REQUIRED", "Nhân viên phải thuộc một cơ sở đối tác.");
        if (type.equals("TRANSFER")) requireActivePartner(targetOrgId);
        RoleChangeRequest value = new RoleChangeRequest();
        value.setCaregiverId(caregiver.getId());
        value.setChangeType(type);
        value.setTargetCaregiverType(request.targetCaregiverType());
        value.setTargetTitle(request.targetTitle());
        value.setTargetPartnerOrgId(targetOrgId);
        RoleChangeRequest saved = requestRepository.save(value);
        audit.record("CAREGIVER_ROLE_CHANGE_REQUESTED", "Caregiver", caregiver.getId(), type + ":" + request.reason());
        return response(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleChangeRequestResponse> mine(UUID accountId) {
        Caregiver caregiver = caregiverRepository
                .findByAccountId(accountId)
                .orElseThrow(() -> notFound("CAREGIVER_PROFILE_NOT_FOUND"));
        return requestRepository.findByCaregiverIdOrderByCreatedAtDesc(caregiver.getId()).stream()
                .map(RoleChangeServiceImpl::response)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleChangeRequestResponse> forPartner(UUID partnerOrgId) {
        requireActivePartner(partnerOrgId);
        return requestRepository
                .findByTargetPartnerOrgIdAndStatusInOrderByCreatedAtAsc(
                        partnerOrgId, List.of("PENDING", "PRELIMINARY_APPROVED"))
                .stream()
                .map(RoleChangeServiceImpl::response)
                .toList();
    }

    @Override
    @Transactional
    public RoleChangeRequestResponse decide(
            UUID partnerOrgId, UUID approverId, UUID requestId, DecideRoleChangeRequest request) {
        requireActivePartner(partnerOrgId);
        if (approverRepository.countByPartnerOrgIdAndActiveTrue(partnerOrgId) < 2
                || approverRepository
                        .findByPartnerOrgIdAndAccountIdAndActiveTrue(partnerOrgId, approverId)
                        .isEmpty())
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "PARTNER_APPROVER_NOT_AUTHORIZED",
                    "Tài khoản không phải người duyệt đang hoạt động của cơ sở này.");
        RoleChangeRequest change =
                requestRepository.findById(requestId).orElseThrow(() -> notFound("ROLE_CHANGE_NOT_FOUND"));
        if (!partnerOrgId.equals(change.getTargetPartnerOrgId())
                || !List.of("PENDING", "PRELIMINARY_APPROVED").contains(change.getStatus()))
            throw new BusinessException(
                    HttpStatus.NOT_FOUND, "ROLE_CHANGE_NOT_FOUND", "Không tìm thấy yêu cầu chờ duyệt của cơ sở này.");
        Caregiver caregiver = caregiverRepository
                .findById(change.getCaregiverId())
                .orElseThrow(() -> notFound("CAREGIVER_NOT_FOUND"));
        if (caregiver.getAccountId().equals(approverId))
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "SELF_REVIEW_FORBIDDEN", "Không được tự duyệt yêu cầu của mình.");
        change.setDecidedBy(approverId);
        change.setDecidedAt(Instant.now());
        if (!request.approved()) {
            change.setStatus("REJECTED");
            change.setRejectReason(request.reason());
        } else {
            if (approvalVoteRepository.existsByTargetTypeAndTargetIdAndApproverId("ROLE_CHANGE", requestId, approverId))
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "PARTNER_APPROVAL_ALREADY_RECORDED",
                        "Bạn đã ghi nhận quyết định cho yêu cầu này.");
            PartnerApprovalVote vote = new PartnerApprovalVote();
            vote.setPartnerOrgId(partnerOrgId);
            vote.setTargetType("ROLE_CHANGE");
            vote.setTargetId(requestId);
            vote.setApproverId(approverId);
            vote.setVote("APPROVE");
            vote.setNote(request.reason());
            vote.setVotedAt(Instant.now());
            approvalVoteRepository.save(vote);
            if (approvalVoteRepository.countByTargetTypeAndTargetIdAndVote("ROLE_CHANGE", requestId, "APPROVE") < 2) {
                change.setStatus("PRELIMINARY_APPROVED");
                RoleChangeRequest saved = requestRepository.save(change);
                audit.record(
                        "CAREGIVER_ROLE_CHANGE_FIRST_APPROVAL", "Caregiver", caregiver.getId(), requestId.toString());
                return response(saved);
            }
        }
        if (request.approved() && "LEAVE".equals(change.getChangeType())) {
            endCurrentAffiliation(caregiver, "CAREGIVER_REQUESTED_LEAVE");
            caregiver.setStatus(CaregiverStatus.SUSPENDED);
            caregiver.setPartnerOrgId(null);
            caregiverRepository.save(caregiver);
            identityRoleClient.revokeRole(caregiver.getAccountId(), "CAREGIVER", "Nhân viên rời cơ sở đối tác");
            outbox.record(
                    "Caregiver",
                    caregiver.getId(),
                    "caregiver.suspended",
                    Map.of("caregiverId", caregiver.getId(), "reasonCode", "AFFILIATION_ENDED"));
            change.setStatus("APPROVED");
        } else if (request.approved()) {
            UUID oldPartner = caregiver.getPartnerOrgId();
            if ("TRANSFER".equals(change.getChangeType()) && oldPartner != null && !oldPartner.equals(partnerOrgId)) {
                endCurrentAffiliation(caregiver, "TRANSFERRED_TO_PARTNER");
                identityRoleClient.revokeRole(caregiver.getAccountId(), "CAREGIVER", "Chuyển cơ sở đối tác");
                identityRoleClient.grantRole(
                        caregiver.getAccountId(),
                        Map.of("role", "CAREGIVER", "partnerOrgId", partnerOrgId, "decidedBy", approverId));
                StaffAffiliation next = new StaffAffiliation();
                next.setCaregiverId(caregiver.getId());
                next.setPartnerOrgId(partnerOrgId);
                next.setStatus("ACTIVE");
                next.setApprovedBy(approverId);
                next.setApprovedAt(Instant.now());
                next.setAssessmentNote(request.reason());
                affiliationRepository.save(next);
                caregiver.setPartnerOrgId(partnerOrgId);
            }
            if (change.getTargetCaregiverType() != null)
                caregiver.setCaregiverType(CaregiverType.valueOf(change.getTargetCaregiverType()));
            if (change.getTargetTitle() != null) caregiver.setTitle(change.getTargetTitle());
            caregiverRepository.save(caregiver);
            change.setStatus("APPROVED");
        }
        RoleChangeRequest saved = requestRepository.save(change);
        audit.record(
                "CAREGIVER_ROLE_CHANGE_DECIDED",
                "Caregiver",
                caregiver.getId(),
                change.getChangeType() + ":" + change.getStatus());
        return response(saved);
    }

    private void endCurrentAffiliation(Caregiver caregiver, String reason) {
        affiliationRepository
                .findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiver.getId(), "ACTIVE")
                .ifPresent(a -> {
                    a.setStatus("ENDED");
                    a.setEndedAt(Instant.now());
                    a.setEndReason(reason);
                    affiliationRepository.save(a);
                });
    }

    private PartnerOrganization requireActivePartner(UUID id) {
        PartnerOrganization partner =
                partnerRepository.findById(id).orElseThrow(() -> notFound("PARTNER_ORG_NOT_FOUND"));
        if (partner.getStatus() != PartnerOrgStatus.ACTIVE)
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "PARTNER_ORG_INACTIVE", "Cơ sở đối tác hiện không hoạt động.");
        return partner;
    }

    private static RoleChangeRequestResponse response(RoleChangeRequest r) {
        return new RoleChangeRequestResponse(
                r.getId(),
                r.getChangeType(),
                r.getTargetCaregiverType(),
                r.getTargetTitle(),
                r.getTargetPartnerOrgId(),
                r.getStatus(),
                r.getCreatedAt(),
                r.getDecidedBy(),
                r.getDecidedAt(),
                r.getRejectReason());
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(HttpStatus.NOT_FOUND, code, "Không tìm thấy dữ liệu nhân viên.");
    }
}
