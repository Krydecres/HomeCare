package vn.homecare.dispatch.service.impl;

import java.time.Duration;
import java.time.Instant;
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
import vn.homecare.dispatch.client.CaregiverCandidateClient;
import vn.homecare.dispatch.client.CatalogRequirementClient;
import vn.homecare.dispatch.client.PartnerApproverClient;
import vn.homecare.dispatch.dto.request.CandidateSearchRequest;
import vn.homecare.dispatch.dto.request.CreateDispatchRequest;
import vn.homecare.dispatch.dto.response.CandidateAssessmentResponse;
import vn.homecare.dispatch.dto.response.CandidateResponse;
import vn.homecare.dispatch.dto.response.DispatchRequestResponse;
import vn.homecare.dispatch.dto.response.ServiceRequirementResponse;
import vn.homecare.dispatch.entity.CaregiverSnapshot;
import vn.homecare.dispatch.entity.DispatchRequest;
import vn.homecare.dispatch.entity.DispatchStatus;
import vn.homecare.dispatch.repository.BusySlotRepository;
import vn.homecare.dispatch.repository.CaregiverSnapshotRepository;
import vn.homecare.dispatch.repository.DispatchRequestRepository;
import vn.homecare.dispatch.repository.ShiftOfferRepository;
import vn.homecare.dispatch.service.MatchingService;
import vn.homecare.dispatch.service.OfferService;
import vn.homecare.dispatch.service.WorkLimitService;

@Service
public class MatchingServiceImpl implements MatchingService {
    @Value("${homecare.dispatch.urgent-search-minutes:30}")
    private int urgentSearchMinutes = 30;

    @Value("${homecare.dispatch.regular-cutoff-hours:2}")
    private int regularCutoffHours = 2;

    @Value("${homecare.dispatch.urgent-offer-minutes:3}")
    private int urgentOfferMinutes = 3;

    @Value("${homecare.dispatch.regular-offer-minutes:10}")
    private int regularOfferMinutes = 10;

    private final DispatchRequestRepository dispatchRepository;
    private final ShiftOfferRepository offerRepository;
    private final BusySlotRepository busySlotRepository;
    private final CaregiverSnapshotRepository snapshotRepository;
    private final CaregiverCandidateClient caregiverClient;
    private final PartnerApproverClient partnerApproverClient;
    private final CatalogRequirementClient catalogClient;
    private final OfferService offerService;
    private final OutboxEventRecorder outbox;
    private final AuditEventRecorder audit;
    private final WorkLimitService workLimitService;

    public MatchingServiceImpl(
            DispatchRequestRepository dispatchRepository,
            ShiftOfferRepository offerRepository,
            BusySlotRepository busySlotRepository,
            CaregiverSnapshotRepository snapshotRepository,
            CaregiverCandidateClient caregiverClient,
            PartnerApproverClient partnerApproverClient,
            CatalogRequirementClient catalogClient,
            OfferService offerService,
            OutboxEventRecorder outbox,
            AuditEventRecorder audit,
            WorkLimitService workLimitService) {
        this.dispatchRepository = dispatchRepository;
        this.offerRepository = offerRepository;
        this.busySlotRepository = busySlotRepository;
        this.snapshotRepository = snapshotRepository;
        this.caregiverClient = caregiverClient;
        this.partnerApproverClient = partnerApproverClient;
        this.catalogClient = catalogClient;
        this.offerService = offerService;
        this.outbox = outbox;
        this.audit = audit;
        this.workLimitService = workLimitService;
    }

    @Override
    @Transactional
    public DispatchRequestResponse createAndMatch(CreateDispatchRequest input) {
        return create(input, true);
    }

    @Override
    @Transactional
    public DispatchRequestResponse createPending(CreateDispatchRequest input) {
        return create(input, false);
    }

    private DispatchRequestResponse create(CreateDispatchRequest input, boolean startSearch) {
        var existing = dispatchRepository.findByShiftId(input.shiftId());
        if (existing.isPresent()) return toResponse(existing.get());
        if (!input.startAt().isBefore(input.endAt())
                || Duration.between(input.startAt(), input.endAt()).getSeconds() > 720 * 60L)
            throw new BusinessException(HttpStatus.BAD_REQUEST, "SHIFT_HOURS_LIMIT", "Ca phải dài từ 1 đến 12 giờ.");
        DispatchRequest request = new DispatchRequest();
        request.setShiftId(input.shiftId());
        request.setBookingId(input.bookingId());
        request.setServiceId(input.serviceId());
        request.setServiceCode(input.serviceCode());
        request.setWardCode(input.wardCode());
        request.setStartAt(input.startAt());
        request.setEndAt(input.endAt());
        request.setLatitude(input.latitude());
        request.setLongitude(input.longitude());
        request.setRequiredSkills(
                input.requiredSkills() == null
                        ? new String[0]
                        : input.requiredSkills().toArray(String[]::new));
        request.setRequiresMedicalLicense(input.requiresMedicalLicense());
        request.setCustomerAcceptsNewCaregivers(input.customerAcceptsNewCaregivers());
        request.setLivesAlone(input.livesAlone());
        request.setHighDependency(input.highDependency());
        request.setBlockedCaregiverIds(
                input.blockedCaregiverIds() == null
                        ? new UUID[0]
                        : input.blockedCaregiverIds().toArray(UUID[]::new));
        Instant deadline = input.urgent()
                ? Instant.now().plus(Duration.ofMinutes(urgentSearchMinutes))
                : input.startAt().minus(Duration.ofHours(regularCutoffHours));
        request.setSearchDeadlineAt(deadline.isAfter(Instant.now()) ? deadline : Instant.now());
        request.setUrgent(input.urgent());
        request.setPartnerOrgId(input.partnerOrgId());
        request.setRadiusKm(5);
        request.setSearchTier(1);
        request.setNextSearchAt(Instant.now());
        if (!startSearch) request.setStatus(DispatchStatus.WAITING_PRIMARY);
        DispatchRequest saved = dispatchRepository.save(request);
        if (startSearch) runMatch(saved, input.requiredSkills(), input.requiresMedicalLicense());
        return toResponse(dispatchRepository.findById(saved.getId()).orElse(saved));
    }

    @Override
    @Transactional
    public void activatePending(UUID bookingId) {
        for (DispatchRequest request : dispatchRepository.findByBookingId(bookingId)) {
            if (request.getStatus() != DispatchStatus.WAITING_PRIMARY) continue;
            request.setStatus(DispatchStatus.SEARCHING);
            request.setNextSearchAt(Instant.now());
            dispatchRepository.save(request);
            runMatch(request, List.of(request.getRequiredSkills()), request.isRequiresMedicalLicense());
        }
    }

    private DispatchRequestResponse toResponse(DispatchRequest request) {
        return new DispatchRequestResponse(
                request.getId(),
                request.getShiftId(),
                request.getBookingId(),
                request.getStatus().name(),
                request.getRadiusKm(),
                request.getAttempt(),
                request.isUrgent(),
                request.getStartAt(),
                request.getEndAt(),
                request.getSelectedCaregiverId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateResponse> candidates(UUID shiftId) {
        DispatchRequest request =
                dispatchRepository.findByShiftId(shiftId).orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        return search(request, request.getRadiusKm(), null, false).stream().toList();
    }

    @Override
    @Transactional(readOnly = true)
    public int countAvailable(UUID shiftId, Instant startAt, Instant endAt) {
        if (startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "Khung giờ không hợp lệ.");
        }
        DispatchRequest request =
                dispatchRepository.findByShiftId(shiftId).orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        ServiceRequirementResponse requirement = catalogClient.getRequirements(request.getServiceId());
        if (requirement == null) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SERVICE_REQUIREMENTS_UNAVAILABLE",
                    "Chưa lấy được yêu cầu chuyên môn.");
        }
        if (Duration.between(startAt, endAt).getSeconds() > requirement.maxShiftHours() * 3600L) return 0;
        List<String> skills = new java.util.ArrayList<>();
        if (requirement.requiredSkills() != null) skills.addAll(requirement.requiredSkills());
        skills.addAll(List.of(request.getRequiredSkills()));
        boolean probationAllowed = requirement.probationAllowed()
                && request.isCustomerAcceptsNewCaregivers()
                && !request.isLivesAlone()
                && !request.isHighDependency()
                && !request.isUrgent();
        CandidateSearchRequest query = new CandidateSearchRequest(
                shiftId,
                request.getServiceId(),
                request.getServiceCode(),
                startAt,
                endAt,
                request.getLatitude(),
                request.getLongitude(),
                20,
                request.isUrgent(),
                skills,
                request.isRequiresMedicalLicense() || requirement.medicalLicenseRequired(),
                probationAllowed,
                requirement.minimumLevel(),
                request.getPartnerOrgId(),
                100,
                List.of(request.getBlockedCaregiverIds()));
        return (int) caregiverClient.search(query).stream()
                .filter(candidate -> workLimitService.isEligible(candidate.caregiverId(), startAt, endAt))
                .count();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateAssessmentResponse> assessCandidates(UUID shiftId) {
        DispatchRequest request =
                dispatchRepository.findByShiftId(shiftId).orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        ServiceRequirementResponse requirement;
        try {
            requirement = catalogClient.getRequirements(request.getServiceId());
        } catch (RuntimeException ex) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SERVICE_REQUIREMENTS_UNAVAILABLE",
                    "Chưa lấy được yêu cầu chuyên môn của dịch vụ.");
        }
        if (requirement == null)
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SERVICE_REQUIREMENTS_UNAVAILABLE",
                    "Dịch vụ chưa có yêu cầu chuyên môn để đánh giá ứng viên.");
        List<String> skills = new java.util.ArrayList<>();
        if (requirement.requiredSkills() != null) skills.addAll(requirement.requiredSkills());
        skills.addAll(List.of(request.getRequiredSkills()));
        boolean probationAllowed = requirement.probationAllowed()
                && request.isCustomerAcceptsNewCaregivers()
                && !request.isLivesAlone()
                && !request.isHighDependency()
                && !request.isUrgent();
        CandidateSearchRequest query = new CandidateSearchRequest(
                request.getShiftId(),
                request.getServiceId(),
                request.getServiceCode(),
                request.getStartAt(),
                request.getEndAt(),
                request.getLatitude(),
                request.getLongitude(),
                request.getRadiusKm(),
                request.isUrgent(),
                skills,
                request.isRequiresMedicalLicense() || requirement.medicalLicenseRequired(),
                probationAllowed,
                requirement.minimumLevel(),
                request.getPartnerOrgId(),
                100,
                List.of(request.getBlockedCaregiverIds()));
        return caregiverClient.assess(query).stream()
                .map(assessment -> {
                    if (!workLimitService.isEligible(
                            assessment.candidate().caregiverId(), request.getStartAt(), request.getEndAt())) {
                        List<String> reasons = new java.util.ArrayList<>(assessment.exclusionReasons());
                        reasons.add("WORK_LIMIT_EXCEEDED");
                        return new CandidateAssessmentResponse(assessment.candidate(), List.copyOf(reasons));
                    }
                    return assessment;
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateResponse> candidatesForBooking(UUID bookingId) {
        return dispatchRepository.findByBookingId(bookingId).stream()
                .filter(r -> r.getStatus() != DispatchStatus.ASSIGNED
                        && r.getStatus() != DispatchStatus.CANCELLED
                        && r.getStatus() != DispatchStatus.REPLACED)
                .min(java.util.Comparator.comparing(DispatchRequest::getStartAt))
                .map(r -> search(r, r.getRadiusKm(), null, false))
                .orElseGet(List::of);
    }

    @Override
    @Transactional
    public void retry(UUID dispatchRequestId) {
        DispatchRequest request = dispatchRepository
                .findById(dispatchRequestId)
                .orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        if (request.getStatus() == DispatchStatus.ASSIGNED
                || request.getStatus() == DispatchStatus.CANCELLED
                || request.getStatus() == DispatchStatus.NO_MATCH) return;
        if (request.getSearchDeadlineAt() != null
                && !request.getSearchDeadlineAt().isAfter(Instant.now())) {
            closeExpiredSearch(request);
            return;
        }
        if (request.getStatus() == DispatchStatus.MANUAL) {
            return;
        }
        if (request.getNextSearchAt() != null && request.getNextSearchAt().isAfter(Instant.now())) return;
        runMatch(request, List.of(request.getRequiredSkills()), request.isRequiresMedicalLicense());
    }

    @Override
    @Transactional
    public void replace(UUID shiftId, String reasonCode, UUID backupCaregiverId) {
        DispatchRequest request =
                dispatchRepository.findByShiftId(shiftId).orElseThrow(() -> notFound("DISPATCH_REQUEST_NOT_FOUND"));
        if (request.getStatus() == DispatchStatus.CANCELLED || request.getStatus() == DispatchStatus.REPLACED) return;
        UUID unavailableCaregiverId = request.getSelectedCaregiverId();
        offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId()).stream()
                .filter(o -> o.getStatus() == vn.homecare.dispatch.entity.OfferStatus.SENT)
                .forEach(o -> {
                    o.setStatus(vn.homecare.dispatch.entity.OfferStatus.CANCELLED);
                    o.setRespondedAt(Instant.now());
                    offerRepository.save(o);
                });
        busySlotRepository.deleteByShiftId(shiftId);
        request.setSelectedCaregiverId(null);
        request.setReplacementRequested(true);
        request.setReplacementCaregiverId(unavailableCaregiverId);
        request.setStatus(DispatchStatus.SEARCHING);
        request.setRadiusKm(10);
        dispatchRepository.save(request);
        Map<String, Object> replacement = new java.util.HashMap<>();
        replacement.put("shiftId", shiftId);
        replacement.put("bookingId", request.getBookingId());
        replacement.put("reasonCode", reasonCode);
        if (unavailableCaregiverId != null) replacement.put("previousCaregiverId", unavailableCaregiverId);
        outbox.record("DispatchRequest", request.getId(), "dispatch.replacement-needed", replacement);
        audit.record("DISPATCH_REPLACEMENT_STARTED", "DispatchRequest", request.getId(), reasonCode);
        runMatch(
                request,
                List.of(request.getRequiredSkills()),
                request.isRequiresMedicalLicense(),
                unavailableCaregiverId == null ? java.util.Set.of() : java.util.Set.of(unavailableCaregiverId),
                backupCaregiverId != null
                        ? backupCaregiverId
                        : dispatchRepository
                                .findBackupByBookingId(request.getBookingId())
                                .orElse(null));
    }

    @Override
    @Transactional
    public void blockCaregiverForBooking(UUID bookingId, UUID caregiverId, UUID backupCaregiverId) {
        Instant now = Instant.now();
        for (DispatchRequest request : dispatchRepository.findByBookingId(bookingId)) {
            if (!request.getStartAt().isAfter(now)
                    || request.getStatus() == DispatchStatus.CANCELLED
                    || request.getStatus() == DispatchStatus.NO_MATCH
                    || request.getStatus() == DispatchStatus.REPLACED) continue;
            java.util.Set<UUID> blocked = new java.util.HashSet<>(List.of(request.getBlockedCaregiverIds()));
            blocked.add(caregiverId);
            request.setBlockedCaregiverIds(blocked.toArray(UUID[]::new));
            dispatchRepository.save(request);
            if (caregiverId.equals(request.getSelectedCaregiverId())) {
                replace(request.getShiftId(), "PRIMARY_LEFT_RECURRING", backupCaregiverId);
                continue;
            }
            boolean cancelledOffer = false;
            for (var offer : offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId())) {
                if (!caregiverId.equals(offer.getCaregiverId())
                        || offer.getStatus() != vn.homecare.dispatch.entity.OfferStatus.SENT) continue;
                offer.setStatus(vn.homecare.dispatch.entity.OfferStatus.CANCELLED);
                offer.setRespondedAt(now);
                offerRepository.save(offer);
                cancelledOffer = true;
            }
            if (cancelledOffer
                    && request.getStatus() == DispatchStatus.OFFERED
                    && offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId()).stream()
                            .noneMatch(offer -> offer.getStatus() == vn.homecare.dispatch.entity.OfferStatus.SENT)) {
                request.setStatus(DispatchStatus.SEARCHING);
                dispatchRepository.save(request);
                runMatch(
                        request,
                        List.of(request.getRequiredSkills()),
                        request.isRequiresMedicalLicense(),
                        java.util.Set.of(caregiverId),
                        backupCaregiverId);
            }
        }
    }

    @Override
    @Transactional
    public void cancelBooking(UUID bookingId) {
        for (DispatchRequest request : dispatchRepository.findByBookingId(bookingId)) {
            request.setStatus(DispatchStatus.CANCELLED);
            request.setSelectedCaregiverId(null);
            dispatchRepository.save(request);
            offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId()).stream()
                    .filter(o -> o.getStatus() == vn.homecare.dispatch.entity.OfferStatus.SENT)
                    .forEach(o -> {
                        o.setStatus(vn.homecare.dispatch.entity.OfferStatus.CANCELLED);
                        o.setRespondedAt(Instant.now());
                        offerRepository.save(o);
                    });
            busySlotRepository.deleteByShiftId(request.getShiftId());
        }
    }

    @Override
    @Transactional
    public void expireOffersAndRetrySearching() {
        Instant now = Instant.now();
        dispatchRepository
                .findByStatusInAndSearchDeadlineAtLessThanEqual(
                        List.of(
                                DispatchStatus.SEARCHING,
                                DispatchStatus.OFFERED,
                                DispatchStatus.MANUAL,
                                DispatchStatus.WAITING_PRIMARY),
                        now)
                .forEach(this::closeExpiredSearch);
        for (var offer :
                offerRepository.findByStatusAndExpiresAtBefore(vn.homecare.dispatch.entity.OfferStatus.SENT, now)) {
            offer.setStatus(vn.homecare.dispatch.entity.OfferStatus.EXPIRED);
            offer.setRespondedAt(now);
            offerRepository.save(offer);
            dispatchRepository.findById(offer.getDispatchRequestId()).ifPresent(request -> {
                boolean open = offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId()).stream()
                        .anyMatch(item -> item.getStatus() == vn.homecare.dispatch.entity.OfferStatus.SENT);
                if (!open && request.getStatus() == DispatchStatus.OFFERED) {
                    workLimitService.release(request.getShiftId());
                    request.setStatus(DispatchStatus.SEARCHING);
                    request.setNextSearchAt(now);
                    dispatchRepository.save(request);
                }
            });
        }
        dispatchRepository
                .findByStatusAndNextSearchAtLessThanEqualOrderByStartAtAsc(DispatchStatus.SEARCHING, now)
                .forEach(request -> retry(request.getId()));
        dispatchRepository
                .findByStatusAndNextSearchAtLessThanEqualOrderByStartAtAsc(DispatchStatus.MANUAL, now)
                .forEach(request -> retry(request.getId()));
    }

    private void runMatch(DispatchRequest request, List<String> additionalSkills, boolean requiresMedicalLicense) {
        runMatch(request, additionalSkills, requiresMedicalLicense, java.util.Set.of(), null);
    }

    private void runMatch(
            DispatchRequest request,
            List<String> additionalSkills,
            boolean requiresMedicalLicense,
            java.util.Set<UUID> excludedCaregivers,
            UUID backupCaregiverId) {
        if (request.getStatus() == DispatchStatus.ASSIGNED
                || request.getStatus() == DispatchStatus.CANCELLED
                || request.getStatus() == DispatchStatus.MANUAL
                || request.getStatus() == DispatchStatus.WAITING_PRIMARY) return;
        if (request.getSearchDeadlineAt() != null
                && !request.getSearchDeadlineAt().isAfter(Instant.now())) {
            closeExpiredSearch(request);
            return;
        }
        ServiceRequirementResponse requirement;
        try {
            requirement = catalogClient.getRequirements(request.getServiceId());
        } catch (RuntimeException ex) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SERVICE_REQUIREMENTS_UNAVAILABLE",
                    "Chưa lấy được yêu cầu chuyên môn của dịch vụ.");
        }
        if (requirement == null)
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SERVICE_REQUIREMENTS_UNAVAILABLE",
                    "Dịch vụ chưa có yêu cầu chuyên môn để ghép nhân viên.");
        if (Duration.between(request.getStartAt(), request.getEndAt()).getSeconds()
                > requirement.maxShiftHours() * 3600L) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SERVICE_SHIFT_LIMIT_EXCEEDED",
                    "Thời lượng ca vượt quá giới hạn của dịch vụ.");
        }
        List<String> skills = new java.util.ArrayList<>();
        if (requirement != null && requirement.requiredSkills() != null) skills.addAll(requirement.requiredSkills());
        if (additionalSkills != null) skills.addAll(additionalSkills);
        boolean medicalRequired =
                requiresMedicalLicense || request.isRequiresMedicalLicense() || requirement.medicalLicenseRequired();
        boolean probationAllowed = requirement.probationAllowed()
                && request.isCustomerAcceptsNewCaregivers()
                && !request.isLivesAlone()
                && !request.isHighDependency()
                && !request.isUrgent();
        String minimumLevel = requirement.minimumLevel();
        List<CandidateResponse> candidates = List.of();
        int radius = Math.min(request.getRadiusKm(), 20);
        UUID primaryCaregiverId = dispatchRepository
                .findPrimaryByBookingId(request.getBookingId())
                .orElse(null);
        candidates = search(request, radius, skills, medicalRequired, probationAllowed, minimumLevel).stream()
                .filter(c -> !excludedCaregivers.contains(c.caregiverId()))
                .filter(c -> !offerRepository
                        .findByDispatchRequestIdAndCaregiverId(request.getId(), c.caregiverId())
                        .filter(o -> o.getStatus() == vn.homecare.dispatch.entity.OfferStatus.ACCEPTED
                                || (o.getStatus() == vn.homecare.dispatch.entity.OfferStatus.DECLINED
                                                || o.getStatus() == vn.homecare.dispatch.entity.OfferStatus.EXPIRED)
                                        && (request.getSearchTier() < 5 || o.getIncentiveVnd() > 0))
                        .isPresent())
                .sorted(java.util.Comparator.comparing(
                                (CandidateResponse c) -> !c.caregiverId().equals(primaryCaregiverId))
                        .thenComparing(c -> !c.caregiverId().equals(backupCaregiverId)))
                .limit(request.getSearchTier() <= 3 ? 5 : 100)
                .toList();
        if (candidates.isEmpty()) {
            request.setAttempt(request.getAttempt() + 1);
            boolean deadlineReached = !request.getSearchDeadlineAt().isAfter(Instant.now());
            if (deadlineReached) {
                finishNoMatch(request);
                return;
            }
            if (request.getSearchTier() < 5) {
                // OQ-009: an exhausted tier advances immediately. Tiers 1..3 use
                // 5/10/20 km; tier 4 removes only the top-ranked preference.
                request.setSearchTier(request.getSearchTier() + 1);
                request.setRadiusKm(request.getSearchTier() == 2 ? 10 : 20);
                request.setStatus(DispatchStatus.SEARCHING);
                dispatchRepository.save(request);
                runMatch(request, additionalSkills, requiresMedicalLicense, excludedCaregivers, backupCaregiverId);
                return;
            }
            request.setSearchTier(6);
            request.setStatus(DispatchStatus.MANUAL);
            request.setNextSearchAt(request.getSearchDeadlineAt());
            dispatchRepository.save(request);
            var escalation = new java.util.HashMap<String, Object>();
            escalation.put("shiftId", request.getShiftId());
            escalation.put("bookingId", request.getBookingId());
            escalation.put("serviceCode", request.getServiceCode());
            if (request.getPartnerOrgId() != null) {
                escalation.put("partnerOrgId", request.getPartnerOrgId());
                escalation.put(
                        "partnerAccountIds", partnerApproverClient.approverAccountIds(request.getPartnerOrgId()));
            }
            outbox.record("DispatchRequest", request.getId(), "dispatch.manual-escalated", escalation);
            audit.record("DISPATCH_MANUAL_ESCALATED", "DispatchRequest", request.getId(), "No eligible candidates");
            return;
        }
        request.setStatus(DispatchStatus.OFFERED);
        request.setAttempt(request.getAttempt() + 1);
        dispatchRepository.save(request);
        int maxParallelOffers = request.isUrgent() ? 5 : 1;
        Instant expiresAt =
                Instant.now().plus(Duration.ofMinutes(request.isUrgent() ? urgentOfferMinutes : regularOfferMinutes));
        for (CandidateResponse candidate :
                candidates.stream().limit(maxParallelOffers).toList()) {
            if (offerService.hasActiveOffer(request.getId(), candidate.caregiverId())) continue;
            CaregiverSnapshot snapshot = snapshotRepository
                    .findByDispatchRequestIdAndCaregiverId(request.getId(), candidate.caregiverId())
                    .orElseGet(CaregiverSnapshot::new);
            snapshot.setDispatchRequestId(request.getId());
            snapshot.setCaregiverId(candidate.caregiverId());
            snapshot.setCaregiverAccountId(candidate.caregiverAccountId());
            snapshot.setCaregiverType(candidate.caregiverType());
            snapshot.setLevel(candidate.level());
            snapshot.setPartnerOrgId(candidate.partnerOrgId());
            snapshot.setLatitude(request.getLatitude());
            snapshot.setLongitude(request.getLongitude());
            snapshot.setRadiusKm(request.getRadiusKm());
            snapshot.setSkills(candidate.matchedSkills().toArray(String[]::new));
            snapshot.setStatus("ACTIVE");
            snapshot.setRatingAverage(candidate.ratingAverage());
            snapshot.setVerified(candidate.verified());
            snapshot.setLicenseValid(candidate.licenseValid());
            snapshot.setProbation(candidate.probation());
            snapshotRepository.save(snapshot);
            offerService.send(request, candidate, expiresAt);
        }
        audit.record(
                "DISPATCH_OFFERS_SENT",
                "DispatchRequest",
                request.getId(),
                request.isUrgent() ? "parallel top 5" : "sequential top candidate");
    }

    private void finishNoMatch(DispatchRequest request) {
        if (request.getStatus() == DispatchStatus.NO_MATCH) return;
        request.setStatus(DispatchStatus.NO_MATCH);
        dispatchRepository.save(request);
        Map<String, Object> noMatch = new java.util.HashMap<>();
        noMatch.put("shiftId", request.getShiftId());
        noMatch.put("bookingId", request.getBookingId());
        noMatch.put("reasonCode", "NO_ELIGIBLE_CAREGIVER");
        noMatch.put("careServiceId", request.getServiceId());
        noMatch.put("startTime", request.getStartAt());
        if (request.getWardCode() != null) noMatch.put("wardCode", request.getWardCode());
        noMatch.put("replacementRequested", request.isReplacementRequested());
        if (request.getReplacementCaregiverId() != null)
            noMatch.put("previousCaregiverId", request.getReplacementCaregiverId());
        outbox.record("DispatchRequest", request.getId(), "dispatch.no-match", noMatch);
        audit.record("DISPATCH_NO_MATCH", "DispatchRequest", request.getId(), "No eligible candidates");
    }

    private void closeExpiredSearch(DispatchRequest request) {
        if (request.getStatus() == DispatchStatus.NO_MATCH
                || request.getStatus() == DispatchStatus.ASSIGNED
                || request.getStatus() == DispatchStatus.CANCELLED) return;
        offerRepository.findByDispatchRequestIdOrderByScoreDesc(request.getId()).stream()
                .filter(offer -> offer.getStatus() == vn.homecare.dispatch.entity.OfferStatus.SENT)
                .forEach(offer -> {
                    offer.setStatus(vn.homecare.dispatch.entity.OfferStatus.CANCELLED);
                    offer.setRespondedAt(Instant.now());
                    offerRepository.save(offer);
                });
        workLimitService.release(request.getShiftId());
        finishNoMatch(request);
    }

    private List<CandidateResponse> search(
            DispatchRequest request, int radius, List<String> skills, boolean medicalRequired) {
        return search(request, radius, skills, medicalRequired, true, "C1");
    }

    private List<CandidateResponse> search(
            DispatchRequest request,
            int radius,
            List<String> skills,
            boolean medicalRequired,
            boolean probationAllowed,
            String minimumLevel) {
        CandidateSearchRequest query = new CandidateSearchRequest(
                request.getShiftId(),
                request.getServiceId(),
                request.getServiceCode(),
                request.getStartAt(),
                request.getEndAt(),
                request.getLatitude(),
                request.getLongitude(),
                radius,
                request.isUrgent(),
                skills == null ? List.of() : skills,
                medicalRequired,
                probationAllowed,
                minimumLevel,
                request.getPartnerOrgId(),
                100,
                List.of(request.getBlockedCaregiverIds()));
        return caregiverClient.search(query).stream()
                .filter(candidate ->
                        workLimitService.isEligible(candidate.caregiverId(), request.getStartAt(), request.getEndAt()))
                .toList();
    }

    private static BusinessException notFound(String code) {
        return new BusinessException(HttpStatus.NOT_FOUND, code, "Không tìm thấy yêu cầu điều phối.");
    }
}
