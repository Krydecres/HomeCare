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
import vn.homecare.dispatch.dto.request.DeclineOfferRequest;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.ShiftOfferResponse;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.entity.OfferStatus;
import vn.homecare.dispatch.entity.ShiftOffer;
import vn.homecare.dispatch.repository.CaregiverSnapshotRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.ShiftOfferRepository;
import vn.homecare.dispatch.service.OfferService;
import vn.homecare.dispatch.service.WorkLimitService;

@Service
public class OfferServiceImpl implements OfferService {
    private final ShiftOfferRepository offerRepository;
    private final DispatchRequestRepository dispatchRepository;
    private final CaregiverSnapshotRepository snapshotRepository;
    private final WorkLimitService workLimitService;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;

    public OfferServiceImpl(
            ShiftOfferRepository offerRepository,
            DispatchRequestRepository dispatchRepository,
            CaregiverSnapshotRepository snapshotRepository,
            WorkLimitService workLimitService,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit) {
        this.offerRepository = offerRepository;
        this.dispatchRepository = dispatchRepository;
        this.snapshotRepository = snapshotRepository;
        this.workLimitService = workLimitService;
        this.outbox = outbox;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShiftOfferResponse> mine(UUID caregiverId) {
        return offerRepository.findByCaregiverIdOrderBySentAtDesc(caregiverId).stream()
                .map(o -> {
                    DispatchRequest request = dispatchRepository
                            .findById(o.getDispatchRequestId())
                            .orElse(null);
                    return response(o, request);
                })
                .toList();
    }

    @Override
    @Transactional
    public ShiftOfferResponse accept(UUID offerId, UUID caregiverId) {
        ShiftOffer offer = offerRepository
                .findByIdAndCaregiverId(offerId, caregiverId)
                .orElseThrow(() -> notFound("OFFER_NOT_FOUND"));
        DispatchRequest request = dispatchRepository
                .findById(offer.getDispatchRequestId())
                .orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        if (offer.getStatus() != OfferStatus.SENT || offer.getExpiresAt().isBefore(Instant.now())) {
            if (offer.getExpiresAt().isBefore(Instant.now())) {
                offer.setStatus(OfferStatus.EXPIRED);
                offerRepository.save(offer);
            }
            throw new BusinessException(
                    HttpStatus.CONFLICT, "OFFER_NOT_ACTIVE", "Lời mời đã hết hạn hoặc không còn hiệu lực.");
        }
        if (request.getStatus() == DispatchStatus.ASSIGNED || request.getStatus() == DispatchStatus.CANCELLED)
            throw new BusinessException(HttpStatus.CONFLICT, "SHIFT_ALREADY_ASSIGNED", "Ca đã được gán hoặc đã hủy.");
        workLimitService.reserve(caregiverId, request.getShiftId(), request.getStartAt(), request.getEndAt());
        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setRespondedAt(Instant.now());
        offerRepository.save(offer);
        request.setStatus(DispatchStatus.ASSIGNED);
        request.setSelectedCaregiverId(caregiverId);
        dispatchRepository.save(request);
        UUID caregiverAccountId = snapshotRepository
                .findByDispatchRequestIdAndCaregiverId(request.getId(), caregiverId)
                .map(snapshot -> snapshot.getCaregiverAccountId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT, "CAREGIVER_ACCOUNT_MISSING", "Thiếu mã tài khoản nhân viên."));
        if (caregiverAccountId == null) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "CAREGIVER_ACCOUNT_MISSING", "Thiếu mã tài khoản nhân viên.");
        }
        offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId()).stream()
                .filter(o -> !o.getId().equals(offerId) && o.getStatus() == OfferStatus.SENT)
                .forEach(o -> {
                    o.setStatus(OfferStatus.CANCELLED);
                    o.setRespondedAt(Instant.now());
                    offerRepository.save(o);
                });
        outbox.record(
                "DispatchRequest",
                request.getId(),
                "dispatch.assigned",
                Map.of(
                        "shiftId",
                        request.getShiftId(),
                        "bookingId",
                        request.getBookingId(),
                        "caregiverId",
                        caregiverId,
                        "caregiverAccountId",
                        caregiverAccountId));
        audit.record("DISPATCH_OFFER_ACCEPTED", "DispatchRequest", request.getId(), "Caregiver accepted offer");
        return response(offer, request);
    }

    @Override
    @Transactional
    public ShiftOfferResponse decline(UUID offerId, UUID caregiverId, DeclineOfferRequest declineRequest) {
        ShiftOffer offer = offerRepository
                .findByIdAndCaregiverId(offerId, caregiverId)
                .orElseThrow(() -> notFound("OFFER_NOT_FOUND"));
        if (offer.getStatus() != OfferStatus.SENT || offer.getExpiresAt().isBefore(Instant.now()))
            throw new BusinessException(
                    HttpStatus.CONFLICT, "OFFER_NOT_ACTIVE", "Lời mời đã hết hạn hoặc không còn hiệu lực.");
        offer.setStatus(OfferStatus.DECLINED);
        offer.setRespondedAt(Instant.now());
        offerRepository.save(offer);
        DispatchRequest request = dispatchRepository
                .findById(offer.getDispatchRequestId())
                .orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        boolean stillOpen = offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId()).stream()
                .anyMatch(o -> o.getStatus() == OfferStatus.SENT);
        if (!stillOpen && request.getStatus() != DispatchStatus.ASSIGNED) {
            workLimitService.release(request.getShiftId());
            request.setStatus(DispatchStatus.SEARCHING);
            request.setAttempt(request.getAttempt() + 1);
            dispatchRepository.save(request);
        }
        audit.record("DISPATCH_OFFER_DECLINED", "DispatchRequest", request.getId(), declineRequest.reason());
        return response(offer, request);
    }

    @Override
    @Transactional
    public ShiftOfferResponse send(DispatchRequest request, CandidateResponse candidate, Instant expiresAt) {
        ShiftOffer offer = offerRepository
                .findByDispatchRequestIdAndCaregiverId(request.getId(), candidate.caregiverId())
                .orElseGet(ShiftOffer::new);
        offer.setDispatchRequestId(request.getId());
        offer.setCaregiverId(candidate.caregiverId());
        offer.setScore(candidate.matchScore());
        offer.setStatus(OfferStatus.SENT);
        offer.setSentAt(Instant.now());
        offer.setRespondedAt(null);
        offer.setExpiresAt(expiresAt);
        ShiftOffer saved = offerRepository.save(offer);
        outbox.record(
                "ShiftOffer",
                saved.getId(),
                "offer.sent",
                Map.of(
                        "offerId",
                        saved.getId(),
                        "shiftId",
                        request.getShiftId(),
                        "caregiverId",
                        candidate.caregiverId(),
                        "expiresAt",
                        expiresAt.toString()));
        return response(saved, request);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveOffer(UUID dispatchRequestId, UUID caregiverId) {
        return offerRepository.existsByDispatchRequestIdAndCaregiverIdAndStatus(
                dispatchRequestId, caregiverId, OfferStatus.SENT);
    }

    @Override
    @Transactional
    public ShiftOfferResponse sendSelected(DispatchRequest request, CandidateResponse candidate) {
        if (request.getStatus() == DispatchStatus.ASSIGNED || request.getStatus() == DispatchStatus.CANCELLED)
            throw new BusinessException(HttpStatus.CONFLICT, "SHIFT_ALREADY_ASSIGNED", "Ca đã được gán hoặc đã hủy.");
        workLimitService.release(request.getShiftId());
        workLimitService.reserve(
                candidate.caregiverId(), request.getShiftId(), request.getStartAt(), request.getEndAt());
        for (ShiftOffer old : offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId())) {
            if (old.getStatus() == OfferStatus.SENT) {
                old.setStatus(OfferStatus.CANCELLED);
                old.setRespondedAt(Instant.now());
                offerRepository.save(old);
            }
        }
        request.setStatus(DispatchStatus.OFFERED);
        request.setSelectedCaregiverId(candidate.caregiverId());
        dispatchRepository.save(request);
        return send(request, candidate, Instant.now().plus(java.time.Duration.ofMinutes(10)));
    }

    @Override
    @Transactional(readOnly = true)
    public ShiftOfferResponse selectedFor(DispatchRequest request) {
        UUID caregiverId = request.getSelectedCaregiverId();
        if (caregiverId == null) throw notFound("SELECTED_OFFER_NOT_FOUND");
        ShiftOffer offer = offerRepository
                .findByDispatchRequestIdAndCaregiverId(request.getId(), caregiverId)
                .orElseThrow(() -> notFound("SELECTED_OFFER_NOT_FOUND"));
        return response(offer, request);
    }

    private static ShiftOfferResponse response(ShiftOffer offer, DispatchRequest request) {
        return new ShiftOfferResponse(
                offer.getId(),
                request == null ? null : request.getShiftId(),
                request == null ? null : request.getBookingId(),
                request == null ? null : request.getServiceCode(),
                request == null ? null : request.getStartAt(),
                request == null ? null : request.getEndAt(),
                offer.getStatus().name(),
                offer.getSentAt(),
                offer.getExpiresAt(),
                null);
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(HttpStatus.NOT_FOUND, code, "Không tìm thấy lời mời hoặc ca điều phối.");
    }
}
