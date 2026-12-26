package vn.homecare.caregiver.service.impl;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.dto.request.CandidateSearchRequest;
import vn.homecare.caregiver.dto.response.CandidateAssessmentResponse;
import vn.homecare.caregiver.dto.response.CandidateResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverLevel;
import vn.homecare.caregiver.entity.CaregiverType;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.SkillSource;
import vn.homecare.caregiver.repository.AvailabilityExceptionRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSkillRepository;
import vn.homecare.caregiver.repository.LeaveRequestRepository;
import vn.homecare.caregiver.repository.UrgentAvailabilityRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.repository.WeeklyAvailabilityRepository;
import vn.homecare.caregiver.repository.WorkAreaRepository;

@Service
public class CandidateSearchServiceImpl implements vn.homecare.caregiver.service.CandidateSearchService {
    private static final ZoneId HOMECARE_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final CaregiverRepository caregiverRepository;
    private final WorkAreaRepository workAreaRepository;
    private final CaregiverSkillRepository skillRepository;
    private final VerificationDocumentRepository documentRepository;
    private final WeeklyAvailabilityRepository weeklyRepository;
    private final LeaveRequestRepository leaveRepository;
    private final UrgentAvailabilityRepository urgentRepository;
    private final AvailabilityExceptionRepository exceptionRepository;

    public CandidateSearchServiceImpl(
            CaregiverRepository caregiverRepository,
            WorkAreaRepository workAreaRepository,
            CaregiverSkillRepository skillRepository,
            VerificationDocumentRepository documentRepository,
            WeeklyAvailabilityRepository weeklyRepository,
            LeaveRequestRepository leaveRepository,
            UrgentAvailabilityRepository urgentRepository,
            AvailabilityExceptionRepository exceptionRepository) {
        this.caregiverRepository = caregiverRepository;
        this.workAreaRepository = workAreaRepository;
        this.skillRepository = skillRepository;
        this.documentRepository = documentRepository;
        this.weeklyRepository = weeklyRepository;
        this.leaveRepository = leaveRepository;
        this.urgentRepository = urgentRepository;
        this.exceptionRepository = exceptionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateResponse> search(CandidateSearchRequest request) {
        if (request.startAt() == null
                || request.endAt() == null
                || !request.startAt().isBefore(request.endAt())
                || Duration.between(request.startAt(), request.endAt()).getSeconds() > 12 * 60L * 60L) return List.of();
        int radius = Math.min(Math.max(request.radiusKm(), 2), 30);
        List<UUID> eligible = workAreaRepository.findEligibleCaregiverIds(
                request.latitude(), request.longitude(), radius, request.serviceId());
        Set<String> requiredSkills = request.requiredSkills() == null
                ? Set.of()
                : request.requiredSkills().stream()
                        .map(s -> s.toLowerCase(java.util.Locale.ROOT))
                        .collect(java.util.stream.Collectors.toSet());
        LocalDate localEndDate = request.endAt().atZone(HOMECARE_ZONE).toLocalDate();
        int weekday = request.startAt().atZone(HOMECARE_ZONE).getDayOfWeek().getValue();
        var localStart = request.startAt().atZone(HOMECARE_ZONE).toLocalTime();
        var localEnd = request.endAt().atZone(HOMECARE_ZONE).toLocalTime();
        return caregiverRepository.findAllById(eligible).stream()
                .filter(c -> c.getStatus() == vn.homecare.caregiver.entity.CaregiverStatus.ACTIVE)
                .filter(c -> request.blockedCaregiverIds() == null
                        || !request.blockedCaregiverIds().contains(c.getId()))
                .filter(c -> !request.requiresMedicalLicense() || c.getCaregiverType() == CaregiverType.NURSE_MEDICAL)
                .filter(c ->
                        request.partnerOrgId() == null || request.partnerOrgId().equals(c.getPartnerOrgId()))
                .filter(c -> request.probationAllowed() || !c.isProbation())
                .filter(c -> request.minimumLevel() == null
                        || levelValue(c.getLevel()) >= levelValue(parseLevel(request.minimumLevel())))
                .filter(c -> !request.requiresMedicalLicense()
                        || documentRepository
                                .findByCaregiverIdAndDocumentType(c.getId(), DocumentType.PRACTICE_LICENSE)
                                .stream()
                                .anyMatch(d -> d.getStatus() == DocumentStatus.VERIFIED
                                        && (d.getExpiresAt() == null
                                                || !d.getExpiresAt().isBefore(localEndDate))))
                .filter(c -> isAvailableFor(c.getId(), request.startAt(), request.endAt()))
                .filter(c -> !leaveRepository.findByCaregiverIdOrderByFromAtDesc(c.getId()).stream()
                        .anyMatch(l -> l.getStatus() == vn.homecare.caregiver.entity.LeaveStatus.APPROVED
                                && l.getFromAt().isBefore(request.endAt())
                                && l.getToAt().isAfter(request.startAt())))
                .filter(c -> !request.urgent()
                        || urgentRepository
                                .findByCaregiverId(c.getId())
                                .filter(u -> u.getEnabledUntil() != null
                                        && u.getEnabledUntil().isAfter(java.time.Instant.now())
                                        && u.getLastSeenAt() != null
                                        && u.getLastSeenAt()
                                                .isAfter(java.time.Instant.now().minus(Duration.ofMinutes(10)))
                                        && u.getLatitude() != null
                                        && u.getLongitude() != null)
                                .isPresent())
                .map(c -> candidate(c, request, requiredSkills))
                .filter(c -> c.matchedSkills().size() == requiredSkills.size())
                .sorted(java.util.Comparator.comparingDouble(CandidateResponse::matchScore)
                        .reversed()
                        .thenComparingDouble(CandidateResponse::distanceKm))
                .limit(Math.min(Math.max(request.limit(), 1), 100))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateAssessmentResponse> assess(CandidateSearchRequest request) {
        if (request.startAt() == null
                || request.endAt() == null
                || !request.startAt().isBefore(request.endAt())
                || Duration.between(request.startAt(), request.endAt()).getSeconds() > 12 * 60L * 60L) return List.of();
        List<UUID> eligibleIds =
                search(request).stream().map(CandidateResponse::caregiverId).toList();
        var assessedIds = new java.util.LinkedHashSet<>(eligibleIds);
        assessedIds.addAll(workAreaRepository.findNearbyCaregiverIds(request.latitude(), request.longitude()));
        Set<String> requiredSkills = request.requiredSkills() == null
                ? Set.of()
                : request.requiredSkills().stream()
                        .map(skill -> skill.toLowerCase(java.util.Locale.ROOT))
                        .collect(java.util.stream.Collectors.toSet());
        LocalDate localEndDate = request.endAt().atZone(HOMECARE_ZONE).toLocalDate();
        return caregiverRepository.findAllById(assessedIds.stream().limit(100).toList()).stream()
                .limit(100)
                .map(caregiver -> {
                    CandidateResponse candidate = candidate(caregiver, request, requiredSkills);
                    if (eligibleIds.contains(caregiver.getId()))
                        return new CandidateAssessmentResponse(candidate, List.of());
                    var area = workAreaRepository
                            .findByCaregiverId(caregiver.getId())
                            .orElseThrow();
                    List<String> reasons = new java.util.ArrayList<>();
                    if (caregiver.getStatus() != vn.homecare.caregiver.entity.CaregiverStatus.ACTIVE)
                        reasons.add("CAREGIVER_NOT_ACTIVE");
                    if (candidate.distanceKm() > Math.min(area.getMaxRadiusKm(), request.radiusKm())
                            || java.util.Arrays.stream(area.getServiceIds()).noneMatch(request.serviceId()::equals))
                        reasons.add("OUTSIDE_SERVICE_AREA");
                    if (request.blockedCaregiverIds() != null
                            && request.blockedCaregiverIds().contains(caregiver.getId()))
                        reasons.add("CUSTOMER_BLOCKED");
                    if (request.partnerOrgId() != null
                            && !request.partnerOrgId().equals(caregiver.getPartnerOrgId()))
                        reasons.add("PARTNER_MISMATCH");
                    if (!request.probationAllowed() && caregiver.isProbation()) reasons.add("PROBATION_NOT_ALLOWED");
                    if (request.minimumLevel() != null
                            && levelValue(caregiver.getLevel()) < levelValue(parseLevel(request.minimumLevel())))
                        reasons.add("LEVEL_TOO_LOW");
                    if (request.requiresMedicalLicense()
                            && (caregiver.getCaregiverType() != CaregiverType.NURSE_MEDICAL
                                    || documentRepository
                                            .findByCaregiverIdAndDocumentType(
                                                    caregiver.getId(), DocumentType.PRACTICE_LICENSE)
                                            .stream()
                                            .noneMatch(document -> document.getStatus() == DocumentStatus.VERIFIED
                                                    && (document.getExpiresAt() == null
                                                            || !document.getExpiresAt()
                                                                    .isBefore(localEndDate)))))
                        reasons.add("MEDICAL_LICENSE_REQUIRED");
                    if (candidate.matchedSkills().size() < requiredSkills.size()) reasons.add("REQUIRED_SKILL_MISSING");
                    if (!isAvailableFor(caregiver.getId(), request.startAt(), request.endAt()))
                        reasons.add("NOT_AVAILABLE");
                    if (leaveRepository.findByCaregiverIdOrderByFromAtDesc(caregiver.getId()).stream()
                            .anyMatch(leave -> leave.getStatus() == vn.homecare.caregiver.entity.LeaveStatus.APPROVED
                                    && leave.getFromAt().isBefore(request.endAt())
                                    && leave.getToAt().isAfter(request.startAt()))) reasons.add("ON_LEAVE");
                    if (request.urgent()
                            && urgentRepository
                                    .findByCaregiverId(caregiver.getId())
                                    .filter(urgent -> urgent.getEnabledUntil() != null
                                            && urgent.getEnabledUntil().isAfter(java.time.Instant.now())
                                            && urgent.getLastSeenAt() != null
                                            && urgent.getLastSeenAt()
                                                    .isAfter(java.time.Instant.now()
                                                            .minus(Duration.ofMinutes(10))))
                                    .isEmpty()) reasons.add("NOT_URGENT_AVAILABLE");
                    if (reasons.isEmpty()) reasons.add("OTHER_HARD_FILTER");
                    return new CandidateAssessmentResponse(candidate, List.copyOf(reasons));
                })
                .toList();
    }

    boolean isAvailableFor(UUID caregiverId, java.time.Instant startAt, java.time.Instant endAt) {
        var weekly = weeklyRepository.findByCaregiverIdOrderByDayOfWeekAscStartTimeAsc(caregiverId);
        var exceptions = exceptionRepository.findByCaregiverIdOrderByOnDateAsc(caregiverId);
        LocalDate firstDay = startAt.atZone(HOMECARE_ZONE).toLocalDate();
        LocalDate lastDay = endAt.minusNanos(1).atZone(HOMECARE_ZONE).toLocalDate();
        LocalDate endDate = endAt.atZone(HOMECARE_ZONE).toLocalDate();
        for (LocalDate date = firstDay; !date.isAfter(lastDay); date = date.plusDays(1)) {
            LocalDate day = date;
            java.time.LocalTime segmentStart =
                    date.equals(firstDay) ? startAt.atZone(HOMECARE_ZONE).toLocalTime() : java.time.LocalTime.MIDNIGHT;
            java.time.LocalTime segmentEnd =
                    date.equals(endDate) ? endAt.atZone(HOMECARE_ZONE).toLocalTime() : java.time.LocalTime.MAX;
            if (segmentStart.equals(segmentEnd) && date.equals(lastDay)) continue;
            var dayExceptions =
                    exceptions.stream().filter(e -> e.getOnDate().equals(day)).toList();
            boolean explicitlyBusy = dayExceptions.stream()
                    .filter(e -> e.getExceptionType() == vn.homecare.caregiver.entity.ExceptionType.BUSY)
                    .anyMatch(e -> overlaps(segmentStart, segmentEnd, e.getStartTime(), e.getEndTime()));
            if (explicitlyBusy) return false;
            boolean weeklyAvailable = weekly.stream()
                    .anyMatch(w -> w.getDayOfWeek() == day.getDayOfWeek().getValue()
                            && !w.getStartTime().isAfter(segmentStart)
                            && !w.getEndTime().isBefore(segmentEnd));
            boolean exceptionAvailable = dayExceptions.stream()
                    .filter(e -> e.getExceptionType() == vn.homecare.caregiver.entity.ExceptionType.AVAILABLE)
                    .anyMatch(e -> (e.getStartTime() == null && e.getEndTime() == null)
                            || (e.getStartTime() != null
                                    && e.getEndTime() != null
                                    && !e.getStartTime().isAfter(segmentStart)
                                    && !e.getEndTime().isBefore(segmentEnd)));
            if (!weeklyAvailable && !exceptionAvailable) return false;
        }
        return true;
    }

    private static boolean overlaps(
            java.time.LocalTime start,
            java.time.LocalTime end,
            java.time.LocalTime exceptionStart,
            java.time.LocalTime exceptionEnd) {
        if (exceptionStart == null || exceptionEnd == null) return true;
        return exceptionStart.isBefore(end) && exceptionEnd.isAfter(start);
    }

    private CandidateResponse candidate(
            Caregiver caregiver, CandidateSearchRequest request, Set<String> requiredSkills) {
        List<String> verifiedSkills = skillRepository.findByCaregiverId(caregiver.getId()).stream()
                .filter(s -> s.getSource() != SkillSource.SELF_REPORTED)
                .map(s -> s.getSkillCode().toLowerCase(java.util.Locale.ROOT))
                .toList();
        List<String> matched =
                requiredSkills.stream().filter(verifiedSkills::contains).toList();
        var area = workAreaRepository.findByCaregiverId(caregiver.getId()).orElseThrow();
        double distance = haversine(request.latitude(), request.longitude(), area.getLatitude(), area.getLongitude());
        double skillScore = requiredSkills.isEmpty() ? 1.0 : (double) matched.size() / requiredSkills.size();
        double score =
                caregiver.getRatingAverage() * 12 + caregiver.getReputationScore() * 0.2 + skillScore * 20 - distance;
        boolean licenseValid = !request.requiresMedicalLicense()
                || documentRepository
                        .findByCaregiverIdAndDocumentType(caregiver.getId(), DocumentType.PRACTICE_LICENSE)
                        .stream()
                        .anyMatch(d -> d.getStatus() == DocumentStatus.VERIFIED
                                && (d.getExpiresAt() == null
                                        || !d.getExpiresAt()
                                                .isBefore(request.endAt()
                                                        .atZone(HOMECARE_ZONE)
                                                        .toLocalDate())));
        return new CandidateResponse(
                caregiver.getId(),
                caregiver.getAccountId(),
                caregiver.getCaregiverType().name(),
                caregiver.getLevel().name(),
                caregiver.getPartnerOrgId(),
                caregiver.getRatingAverage(),
                caregiver.getReputationScore(),
                distance,
                score,
                matched,
                caregiver.isProbation(),
                caregiver.getStatus().name().equals("ACTIVE"),
                licenseValid,
                area.getLatitude(),
                area.getLongitude());
    }

    private static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                        * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2)
                        * Math.sin(dLon / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static CaregiverLevel parseLevel(String value) {
        try {
            return CaregiverLevel.valueOf(value);
        } catch (RuntimeException ex) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "minimumLevel is invalid");
        }
    }

    private static int levelValue(CaregiverLevel level) {
        return level.ordinal() + 1;
    }
}
