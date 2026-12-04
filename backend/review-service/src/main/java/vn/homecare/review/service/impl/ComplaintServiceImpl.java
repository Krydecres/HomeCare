package vn.homecare.review.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.review.dto.request.ComplaintSearchRequest;
import vn.homecare.review.dto.request.CreateComplaintRequest;
import vn.homecare.review.dto.request.RespondComplaintRequest;
import vn.homecare.review.dto.response.ComplaintResponse;
import vn.homecare.review.entity.Complaint;
import vn.homecare.review.entity.ComplaintCategory;
import vn.homecare.review.entity.ComplaintStatus;
import vn.homecare.review.entity.CompletedShift;
import vn.homecare.review.event.DisputeOpenedEvent;
import vn.homecare.review.mapper.ComplaintMapper;
import vn.homecare.review.repository.ComplaintRepository;
import vn.homecare.review.repository.CompletedShiftRepository;
import vn.homecare.review.security.ReviewActorResolver;
import vn.homecare.review.service.ComplaintService;

@Service
public class ComplaintServiceImpl implements ComplaintService {

    private static final Duration COMPLAINT_SUBMIT_WINDOW = Duration.ofHours(72);
    private static final Duration FIRST_RESPONSE_SLA = Duration.ofHours(24);
    private static final Duration CAREGIVER_RESPONSE_WINDOW = Duration.ofHours(48);

    private final ComplaintRepository complaintRepository;
    private final CompletedShiftRepository completedShiftRepository;
    private final ComplaintMapper complaintMapper;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public ComplaintServiceImpl(
            ComplaintRepository complaintRepository,
            CompletedShiftRepository completedShiftRepository,
            ComplaintMapper complaintMapper,
            OutboxEventRecorder outboxEventRecorder,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.complaintRepository = complaintRepository;
        this.completedShiftRepository = completedShiftRepository;
        this.complaintMapper = complaintMapper;
        this.outboxEventRecorder = outboxEventRecorder;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ComplaintResponse createComplaint(Jwt jwt, CreateComplaintRequest request) {
        UUID complainantId = ReviewActorResolver.accountId(jwt);
        ComplaintCategory category = ComplaintCategory.valueOf(request.category());
        Instant now = Instant.now(clock);

        UUID caregiverId = request.targetCaregiverId();
        if (request.shiftId() != null) {
            CompletedShift shift =
                    completedShiftRepository.findByShiftId(request.shiftId()).orElse(null);
            if (shift != null) {
                if (category != ComplaintCategory.OFF_PLATFORM_DEAL
                        && now.isAfter(shift.getCompletedAt().plus(COMPLAINT_SUBMIT_WINDOW))) {
                    throw new BusinessException(
                            HttpStatus.CONFLICT,
                            "COMPLAINT_WINDOW_CLOSED",
                            "Khiếu nại chất lượng/ca cần gửi trong vòng 72 giờ sau khi kết thúc ca (US-12-004).");
                }
                if (caregiverId == null) {
                    caregiverId = shift.getCaregiverId();
                }
            }
        }

        String priority = (category == ComplaintCategory.SAFETY || category == ComplaintCategory.PROPERTY_LOSS)
                ? "URGENT"
                : (category == ComplaintCategory.OFF_PLATFORM_DEAL ? "HIGH" : "NORMAL");

        Short strikeNumber = null;
        boolean rewardEligible = false;
        if (category == ComplaintCategory.OFF_PLATFORM_DEAL) {
            rewardEligible = true;
            if (caregiverId != null) {
                long previous = complaintRepository.countByTargetCaregiverIdAndCategory(
                        caregiverId, ComplaintCategory.OFF_PLATFORM_DEAL);
                strikeNumber = (short) (previous + 1);
            }
        }

        Complaint complaint = new Complaint();
        complaint.setShiftId(request.shiftId());
        complaint.setComplainantAccountId(complainantId);
        complaint.setTargetCaregiverId(caregiverId);
        complaint.setCategory(category);
        complaint.setDescription(request.description().trim());
        complaint.setEvidenceKeys(request.evidenceKeys() == null ? List.of() : List.copyOf(request.evidenceKeys()));
        complaint.setStatus(ComplaintStatus.AWAITING_RESPONSE);
        complaint.setPriority(priority);
        complaint.setSlaDueAt(now.plus(FIRST_RESPONSE_SLA));
        complaint.setCaregiverResponseDueAt(now.plus(CAREGIVER_RESPONSE_WINDOW));
        complaint.setOffPlatformStrikeNumber(strikeNumber);
        complaint.setRewardVoucherEligible(rewardEligible);

        Complaint saved = complaintRepository.save(complaint);

        // US-12-004: emit dispute.opened so payment-service places a hold on the shift escrow/wallet
        outboxEventRecorder.record(
                "Complaint",
                saved.getId(),
                "dispute.opened",
                new DisputeOpenedEvent(
                        saved.getId(),
                        saved.getShiftId(),
                        saved.getComplainantAccountId(),
                        saved.getTargetCaregiverId(),
                        saved.getCategory().name(),
                        saved.getPriority(),
                        now));
        auditEventRecorder.record(
                "COMPLAINT_OPENED",
                "Complaint",
                saved.getId(),
                saved.getCategory().name());
        return complaintMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ComplaintResponse> listComplaints(Jwt jwt, ComplaintSearchRequest filter, Pageable pageable) {
        Set<String> roles = ReviewActorResolver.currentRoles();
        UUID actorId = ReviewActorResolver.accountId(jwt);

        Page<Complaint> page;
        if (roles.contains("DISPATCHER") || roles.contains("ADMIN")) {
            if (filter != null && filter.status() != null && !filter.status().isBlank()) {
                page = complaintRepository.findByStatusOrderByCreatedAtDesc(
                        ComplaintStatus.valueOf(filter.status().trim().toUpperCase()), pageable);
            } else {
                page = complaintRepository.findAllByOrderByCreatedAtDesc(pageable);
            }
        } else {
            page = complaintRepository.findByComplainantAccountIdOrderByCreatedAtDesc(actorId, pageable);
        }
        return page.map(complaintMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ComplaintResponse getComplaint(Jwt jwt, UUID id) {
        Complaint complaint = complaintRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "COMPLAINT_NOT_FOUND", "Không tìm thấy khiếu nại."));
        Set<String> roles = ReviewActorResolver.currentRoles();
        UUID actorId = ReviewActorResolver.accountId(jwt);
        if (!roles.contains("DISPATCHER")
                && !roles.contains("ADMIN")
                && !complaint.getComplainantAccountId().equals(actorId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "COMPLAINT_FORBIDDEN", "Bạn không có quyền xem khiếu nại này.");
        }
        return complaintMapper.toResponse(complaint);
    }

    @Override
    @Transactional
    public ComplaintResponse respondComplaint(Jwt jwt, UUID id, RespondComplaintRequest request) {
        Complaint complaint = complaintRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "COMPLAINT_NOT_FOUND", "Không tìm thấy khiếu nại."));
        UUID actorId = ReviewActorResolver.accountId(jwt);
        Set<String> roles = ReviewActorResolver.currentRoles();

        List<Map<String, Object>> updatedResponses = new ArrayList<>(complaint.getResponses());
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("actorAccountId", actorId.toString());
        entry.put("role", roles.contains("DISPATCHER") ? "DISPATCHER" : "CAREGIVER");
        entry.put("message", request.message().trim());
        entry.put("attachmentKeys", request.attachmentKeys() == null ? List.of() : request.attachmentKeys());
        entry.put("respondedAt", Instant.now(clock).toString());
        updatedResponses.add(entry);

        complaint.setResponses(updatedResponses);
        complaint.setStatus(ComplaintStatus.IN_DISPUTE);
        if (roles.contains("DISPATCHER") && complaint.getAssigneeId() == null) {
            complaint.setAssigneeId(actorId);
        }

        Complaint saved = complaintRepository.save(complaint);
        auditEventRecorder.record("COMPLAINT_RESPONDED", "Complaint", saved.getId(), null);
        return complaintMapper.toResponse(saved);
    }
}
