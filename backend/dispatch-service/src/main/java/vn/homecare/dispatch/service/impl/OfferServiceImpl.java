package vn.homecare.dispatch.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.dispatch.client.BookingShiftClient;
import vn.homecare.dispatch.client.BookingShiftView;
import vn.homecare.dispatch.client.CareContextClient;
import vn.homecare.dispatch.client.CareContextView;
import vn.homecare.dispatch.client.CaregiverAccountClient;
import vn.homecare.dispatch.client.EarningEstimateClient;
import vn.homecare.dispatch.client.EarningEstimateView;
import vn.homecare.dispatch.dto.request.DeclineOfferRequest;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.OfferPreviewResponse;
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
    private final BookingShiftClient bookingShiftClient;
    private final CareContextClient careContextClient;
    private final EarningEstimateClient earningEstimateClient;
    private final CaregiverAccountClient caregiverAccountClient;

    @Value("${homecare.dispatch.hard-shift-incentive-bps:1000}")
    private int hardShiftIncentiveBps = 1000;

    public OfferServiceImpl(
            ShiftOfferRepository offerRepository,
            DispatchRequestRepository dispatchRepository,
            CaregiverSnapshotRepository snapshotRepository,
            WorkLimitService workLimitService,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            BookingShiftClient bookingShiftClient,
            CareContextClient careContextClient,
            EarningEstimateClient earningEstimateClient,
            CaregiverAccountClient caregiverAccountClient) {
        this.offerRepository = offerRepository;
        this.dispatchRepository = dispatchRepository;
        this.snapshotRepository = snapshotRepository;
        this.workLimitService = workLimitService;
        this.outbox = outbox;
        this.audit = audit;
        this.bookingShiftClient = bookingShiftClient;
        this.careContextClient = careContextClient;
        this.earningEstimateClient = earningEstimateClient;
        this.caregiverAccountClient = caregiverAccountClient;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShiftOfferResponse> mine(UUID caregiverId) {
        return offerRepository.findByCaregiverIdOrderBySentAtDesc(caregiverId).stream()
                .map(o -> {
                    DispatchRequest request = dispatchRepository
                            .findById(o.getDispatchRequestId())
                            .orElse(null);
                    return o.getStatus() == OfferStatus.SENT && request != null
                            ? response(o, request, preview(o, request))
                            : response(o, request);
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
        BookingShiftView shift = bookingShiftClient.getShift(request.getShiftId());
        if (shift.careRecipientId() == null) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "CARE_RECIPIENT_MISSING",
                    "Thiếu hồ sơ người được chăm sóc của ca.");
        }
        UUID caregiverAccountId = snapshotRepository
                .findByDispatchRequestIdAndCaregiverId(request.getId(), caregiverId)
                .map(snapshot -> snapshot.getCaregiverAccountId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT, "CAREGIVER_ACCOUNT_MISSING", "Thiếu mã tài khoản nhân viên."));
        if (caregiverAccountId == null) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "CAREGIVER_ACCOUNT_MISSING", "Thiếu mã tài khoản nhân viên.");
        }
        if (!caregiverAccountClient.canReceive(caregiverAccountId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "CAREGIVER_RECEIVING_BLOCKED", "Nhân viên đang tạm khóa nhận ca.");
        }
        workLimitService.reserve(caregiverId, request.getShiftId(), request.getStartAt(), request.getEndAt());
        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setRespondedAt(Instant.now());
        offerRepository.save(offer);
        request.setStatus(DispatchStatus.ASSIGNED);
        request.setSelectedCaregiverId(caregiverId);
        dispatchRepository.save(request);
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
                        caregiverAccountId,
                        "incentiveVnd",
                        offer.getIncentiveVnd()));
        audit.record("DISPATCH_OFFER_ACCEPTED", "DispatchRequest", request.getId(), "Caregiver accepted offer");
        return response(offer, request, null, shift.careRecipientId());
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
        offer.setDeclineReason(declineRequest.reason());
        offer.setCountsTowardsAcceptanceRate(
                !"SAFETY".equals(declineRequest.reason()) && !"INFECTIOUS_RISK".equals(declineRequest.reason()));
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
        long incentiveVnd = request.getSearchTier() >= 5
                ? java.math.BigDecimal.valueOf(bookingShiftClient
                                .getShift(request.getShiftId())
                                .priceVnd())
                        .multiply(java.math.BigDecimal.valueOf(hardShiftIncentiveBps))
                        .divide(java.math.BigDecimal.valueOf(10_000), 0, java.math.RoundingMode.DOWN)
                        .longValueExact()
                : 0L;
        offer.setIncentiveVnd(incentiveVnd);
        offer.setStatus(OfferStatus.SENT);
        offer.setSentAt(Instant.now());
        offer.setRespondedAt(null);
        offer.setDeclineReason(null);
        offer.setCountsTowardsAcceptanceRate(true);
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
                        expiresAt.toString(),
                        "incentiveVnd",
                        incentiveVnd));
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
        return response(offer, request, null, null);
    }

    private static ShiftOfferResponse response(
            ShiftOffer offer, DispatchRequest request, OfferPreviewResponse preview) {
        return response(offer, request, preview, null);
    }

    private static ShiftOfferResponse response(
            ShiftOffer offer, DispatchRequest request, OfferPreviewResponse preview, UUID careRecipientId) {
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
                preview == null || preview.wardCode() == null ? null : "Phường/Xã " + preview.wardCode(),
                preview,
                careRecipientId);
    }

    private OfferPreviewResponse preview(ShiftOffer offer, DispatchRequest request) {
        BookingShiftView shift = bookingShiftClient.getShift(request.getShiftId());
        CareContextView context = careContextClient.getCareContext(shift.careRecipientId());
        EarningEstimateView earning = earningEstimateClient.estimate(shift.priceVnd(), offer.getCaregiverId());
        Integer age = context.dateOfBirth() == null
                ? null
                : Math.toIntExact(ChronoUnit.YEARS.between(context.dateOfBirth(), LocalDate.now(ZoneOffset.UTC)));
        Double distanceKm = snapshotRepository
                .findByDispatchRequestIdAndCaregiverId(request.getId(), offer.getCaregiverId())
                .map(snapshot -> distanceKm(
                        request.getLatitude(), request.getLongitude(), snapshot.getLatitude(), snapshot.getLongitude()))
                .orElse(null);
        return new OfferPreviewResponse(
                shift.wardCode(),
                distanceKm,
                age,
                context.gender(),
                context.mobilityLevel(),
                context.infectiousPpeRequired(),
                context.hasIndoorCamera(),
                context.hasPets(),
                context.livesAlone(),
                earning.grossVnd(),
                earning.commissionVnd(),
                earning.taxVnd(),
                earning.netVnd(),
                offer.getIncentiveVnd());
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double latitude = Math.toRadians(lat2 - lat1);
        double longitude = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(latitude / 2), 2)
                + Math.cos(Math.toRadians(lat1))
                        * Math.cos(Math.toRadians(lat2))
                        * Math.pow(Math.sin(longitude / 2), 2);
        return Math.round(6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10.0) / 10.0;
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(HttpStatus.NOT_FOUND, code, "Không tìm thấy lời mời hoặc ca điều phối.");
    }
}
