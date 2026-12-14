package vn.homecare.review.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.review.dto.request.AppealDisputeRequest;
import vn.homecare.review.dto.request.ResolveDisputeRequest;
import vn.homecare.review.dto.response.DisputeResponse;
import vn.homecare.review.entity.Complaint;
import vn.homecare.review.entity.ComplaintStatus;
import vn.homecare.review.entity.Dispute;
import vn.homecare.review.entity.DisputeDecision;
import vn.homecare.review.event.DisputeResolvedEvent;
import vn.homecare.review.mapper.ComplaintMapper;
import vn.homecare.review.repository.ComplaintRepository;
import vn.homecare.review.repository.DisputeRepository;
import vn.homecare.review.security.ReviewActorResolver;
import vn.homecare.review.service.DisputeService;
import vn.homecare.review.service.ReputationService;

@Service
public class DisputeServiceImpl implements DisputeService {

    private final DisputeRepository disputeRepository;
    private final ComplaintRepository complaintRepository;
    private final ReputationService reputationService;
    private final ComplaintMapper complaintMapper;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public DisputeServiceImpl(
            DisputeRepository disputeRepository,
            ComplaintRepository complaintRepository,
            ReputationService reputationService,
            ComplaintMapper complaintMapper,
            OutboxEventRecorder outboxEventRecorder,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.disputeRepository = disputeRepository;
        this.complaintRepository = complaintRepository;
        this.reputationService = reputationService;
        this.complaintMapper = complaintMapper;
        this.outboxEventRecorder = outboxEventRecorder;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public DisputeResponse getByComplaintOrId(UUID id) {
        Dispute dispute = disputeRepository
                .findById(id)
                .or(() -> disputeRepository.findByComplaintId(id))
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "DISPUTE_NOT_FOUND", "Chưa có quyết định tranh chấp."));
        return complaintMapper.toDisputeResponse(dispute);
    }

    @Override
    @Transactional
    public DisputeResponse resolve(Jwt jwt, UUID complaintOrDisputeId, ResolveDisputeRequest request) {
        Complaint complaint = complaintRepository
                .findById(complaintOrDisputeId)
                .orElseGet(() -> disputeRepository
                        .findById(complaintOrDisputeId)
                        .flatMap(d -> complaintRepository.findById(d.getComplaintId()))
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND,
                                "COMPLAINT_NOT_FOUND",
                                "Không tìm thấy hồ sơ khiếu nại/tranh chấp.")));

        DisputeDecision decision = DisputeDecision.valueOf(request.decision());
        UUID resolverId = ReviewActorResolver.accountId(jwt);
        Instant now = Instant.now(clock);

        Dispute dispute = disputeRepository.findByComplaintId(complaint.getId()).orElseGet(Dispute::new);
        dispute.setComplaintId(complaint.getId());
        dispute.setShiftId(complaint.getShiftId());
        dispute.setDecision(decision);
        dispute.setAmountVnd(request.refundAmountVnd());
        dispute.setDecisionNote(request.decisionNote().trim());
        dispute.setResolvedBy(resolverId);
        dispute.setResolvedAt(now);

        Dispute saved = disputeRepository.save(dispute);

        complaint.setStatus(decision == DisputeDecision.REJECTED ? ComplaintStatus.REJECTED : ComplaintStatus.RESOLVED);
        complaintRepository.save(complaint);

        outboxEventRecorder.record(
                "Dispute",
                saved.getId(),
                "dispute.resolved",
                new DisputeResolvedEvent(
                        saved.getId(),
                        complaint.getId(),
                        complaint.getShiftId(),
                        complaint.getTargetCaregiverId(),
                        decision.name(),
                        saved.getAmountVnd(),
                        resolverId,
                        now));
        auditEventRecorder.record("DISPUTE_RESOLVED", "Dispute", saved.getId(), decision.name());

        if (complaint.getTargetCaregiverId() != null && decision != DisputeDecision.REJECTED) {
            reputationService.recalculate(complaint.getTargetCaregiverId(), "DISPUTE_" + decision.name());
        }

        return complaintMapper.toDisputeResponse(saved);
    }

    @Override
    @Transactional
    public DisputeResponse appeal(Jwt jwt, UUID disputeId, AppealDisputeRequest request) {
        Dispute dispute = disputeRepository
                .findById(disputeId)
                .or(() -> disputeRepository.findByComplaintId(disputeId))
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "DISPUTE_NOT_FOUND", "Không tìm thấy quyết định tranh chấp."));

        Set<String> roles = ReviewActorResolver.currentRoles();
        // US-12-005: Each party is allowed at most ONE appeal against the dispute resolution.
        if (roles.contains("CAREGIVER")) {
            if (dispute.isCaregiverAppealed()) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "APPEAL_LIMIT_REACHED",
                        "Nhân viên chỉ được khiếu nại lại quyết định 1 lần.");
            }
            dispute.setCaregiverAppealed(true);
        } else {
            if (dispute.isCustomerAppealed()) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "APPEAL_LIMIT_REACHED",
                        "Khách hàng chỉ được khiếu nại lại quyết định 1 lần.");
            }
            dispute.setCustomerAppealed(true);
        }
        dispute.setAppealNote(request.appealNote().trim());
        Dispute saved = disputeRepository.save(dispute);

        complaintRepository.findById(dispute.getComplaintId()).ifPresent(c -> {
            c.setStatus(ComplaintStatus.IN_DISPUTE);
            complaintRepository.save(c);
        });
        auditEventRecorder.record("DISPUTE_APPEALED", "Dispute", saved.getId(), saved.getAppealNote());
        return complaintMapper.toDisputeResponse(saved);
    }
}
