package vn.homecare.dispatch.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.dto.request.DispatchQueueRequest;
import vn.homecare.dispatch.dto.request.ManualAssignRequest;
import vn.homecare.dispatch.dto.response.AssignmentResponse;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.CandidateScoreResponse;
import vn.homecare.dispatch.dto.response.DispatchQueueItemResponse;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.entity.ManualAssignment;
import vn.homecare.dispatch.repository.CaregiverSnapshotRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.ManualAssignmentRepository;
import vn.homecare.dispatch.service.ManualDispatchService;
import vn.homecare.dispatch.service.MatchingService;
import vn.homecare.dispatch.service.OfferService;
import vn.homecare.dispatch.service.WorkLimitService;

@Service
public class ManualDispatchServiceImpl implements ManualDispatchService {
    private final DispatchRequestRepository dispatchRepository;
    private final CaregiverSnapshotRepository snapshotRepository;
    private final ManualAssignmentRepository assignmentRepository;
    private final MatchingService matchingService;
    private final OfferService offerService;
    private final WorkLimitService workLimitService;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;

    public ManualDispatchServiceImpl(
            DispatchRequestRepository dispatchRepository,
            CaregiverSnapshotRepository snapshotRepository,
            ManualAssignmentRepository assignmentRepository,
            MatchingService matchingService,
            OfferService offerService,
            WorkLimitService workLimitService,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit) {
        this.dispatchRepository = dispatchRepository;
        this.snapshotRepository = snapshotRepository;
        this.assignmentRepository = assignmentRepository;
        this.matchingService = matchingService;
        this.offerService = offerService;
        this.workLimitService = workLimitService;
        this.outbox = outbox;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DispatchQueueItemResponse> queue(DispatchQueueRequest query) {
        int page = Math.max(0, query.page()), size = Math.min(Math.max(query.size(), 1), 100);
        return dispatchRepository.findAll().stream()
                .filter(r -> query.status() == null
                        ? r.getStatus() == DispatchStatus.SEARCHING
                                || r.getStatus() == DispatchStatus.OFFERED
                                || r.getStatus() == DispatchStatus.MANUAL
                                || r.getStatus() == DispatchStatus.NO_MATCH
                        : r.getStatus().name().equalsIgnoreCase(query.status()))
                .filter(r -> query.urgent() == null || r.isUrgent() == query.urgent())
                .sorted(java.util.Comparator.comparing(DispatchRequest::getStartAt))
                .skip((long) page * size)
                .limit(size)
                .map(r -> new DispatchQueueItemResponse(
                        r.getShiftId(),
                        r.getBookingId(),
                        r.getServiceCode(),
                        r.getStartAt(),
                        r.getEndAt(),
                        r.isUrgent(),
                        r.getStatus().name(),
                        r.getRadiusKm(),
                        r.getAttempt(),
                        snapshotRepository.countByDispatchRequestId(r.getId())))
                .toList();
    }

    @Override
    @Transactional
    public List<CandidateScoreResponse> candidates(UUID shiftId) {
        return matchingService.assessCandidates(shiftId).stream()
                .map(assessment -> score(assessment.candidate(), assessment.exclusionReasons()))
                .toList();
    }

    @Override
    @Transactional
    public AssignmentResponse assign(UUID shiftId, UUID dispatcherId, ManualAssignRequest assignmentRequest) {
        DispatchRequest dispatch =
                dispatchRepository.findByShiftId(shiftId).orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        if (dispatch.getStatus() == DispatchStatus.ASSIGNED || dispatch.getStatus() == DispatchStatus.CANCELLED)
            throw new BusinessException(HttpStatus.CONFLICT, "SHIFT_ALREADY_ASSIGNED", "Ca đã được gán hoặc đã hủy.");
        CandidateResponse candidate = matchingService.assessCandidates(shiftId).stream()
                .filter(assessment -> assessment.candidate().caregiverId().equals(assignmentRequest.caregiverId())
                        && assessment.exclusionReasons().isEmpty())
                .map(vn.homecare.dispatch.dto.response.CandidateAssessmentResponse::candidate)
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "CAREGIVER_NOT_ELIGIBLE",
                        "Nhân viên không đạt bộ lọc bắt buộc hoặc không rảnh trong khung giờ này."));
        if (!assignmentRequest.caregiverAcceptedByPhone()) {
            offerService.send(dispatch, candidate, Instant.now().plus(java.time.Duration.ofMinutes(5)));
            audit.record("MANUAL_DISPATCH_OFFER_SENT", "DispatchRequest", dispatch.getId(), assignmentRequest.reason());
            return new AssignmentResponse(
                    shiftId, candidate.caregiverId(), "OFFER_SENT", Instant.now(), assignmentRequest.reason());
        }
        if (candidate.caregiverAccountId() == null) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "CAREGIVER_ACCOUNT_MISSING", "Thiếu mã tài khoản nhân viên.");
        }
        workLimitService.reserve(
                candidate.caregiverId(), dispatch.getShiftId(), dispatch.getStartAt(), dispatch.getEndAt());
        dispatch.setStatus(DispatchStatus.ASSIGNED);
        dispatch.setSelectedCaregiverId(candidate.caregiverId());
        dispatchRepository.save(dispatch);
        ManualAssignment record = new ManualAssignment();
        record.setDispatchRequestId(dispatch.getId());
        record.setDispatcherId(dispatcherId);
        record.setCaregiverId(candidate.caregiverId());
        record.setReason(assignmentRequest.reason().strip());
        assignmentRepository.save(record);
        outbox.record(
                "DispatchRequest",
                dispatch.getId(),
                "dispatch.assigned",
                Map.of(
                        "shiftId",
                        shiftId,
                        "bookingId",
                        dispatch.getBookingId(),
                        "caregiverId",
                        candidate.caregiverId(),
                        "caregiverAccountId",
                        candidate.caregiverAccountId()));
        audit.record("MANUAL_DISPATCH_ASSIGNED", "DispatchRequest", dispatch.getId(), assignmentRequest.reason());
        return new AssignmentResponse(
                shiftId, candidate.caregiverId(), "ASSIGNED", Instant.now(), assignmentRequest.reason());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateScoreResponse> suggestions(UUID bookingId) {
        DispatchRequest dispatch = dispatchRepository.findByBookingId(bookingId).stream()
                .filter(r -> r.getStatus() != DispatchStatus.CANCELLED && r.getStatus() != DispatchStatus.ASSIGNED)
                .findFirst()
                .orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        return matchingService.candidates(dispatch.getShiftId()).stream()
                .map(this::score)
                .toList();
    }

    @Override
    @Transactional
    public vn.homecare.dispatch.dto.response.ShiftOfferResponse select(UUID bookingId, UUID caregiverId) {
        DispatchRequest dispatch = dispatchRepository.findByBookingId(bookingId).stream()
                .filter(r -> r.getStatus() != DispatchStatus.CANCELLED && r.getStatus() != DispatchStatus.ASSIGNED)
                .findFirst()
                .orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        CandidateResponse candidate = matchingService.candidates(dispatch.getShiftId()).stream()
                .filter(c -> c.caregiverId().equals(caregiverId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNPROCESSABLE_CONTENT,
                        "CAREGIVER_NOT_ELIGIBLE",
                        "Nhân viên không đạt bộ lọc bắt buộc hoặc không rảnh trong khung giờ này."));
        return offerService.sendSelected(dispatch, candidate);
    }

    private CandidateScoreResponse score(CandidateResponse c) {
        return score(c, List.of());
    }

    private CandidateScoreResponse score(CandidateResponse c, List<String> exclusionReasons) {
        return new CandidateScoreResponse(
                c.caregiverId(),
                c.caregiverType(),
                c.level(),
                c.ratingAverage(),
                c.reputationScore(),
                c.distanceKm(),
                c.matchScore(),
                c.matchedSkills(),
                c.probation(),
                c.verified(),
                c.licenseValid(),
                exclusionReasons,
                exclusionReasons.isEmpty() ? c.latitude() : null,
                exclusionReasons.isEmpty() ? c.longitude() : null);
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(HttpStatus.NOT_FOUND, code, "Không tìm thấy ca điều phối.");
    }
}
