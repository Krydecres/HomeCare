package vn.homecare.carerecord.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.carerecord.client.CaregiverProfileClient;
import vn.homecare.carerecord.client.CustomerCareRecipientClient;
import vn.homecare.carerecord.client.ObjectStorageClient;
import vn.homecare.carerecord.client.ShiftClient;
import vn.homecare.carerecord.client.dto.CareContextResponse;
import vn.homecare.carerecord.client.dto.ShiftSnapshot;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;
import vn.homecare.carerecord.entity.*;
import vn.homecare.carerecord.mapper.*;
import vn.homecare.carerecord.repository.*;
import vn.homecare.carerecord.security.CareRecordActor;
import vn.homecare.carerecord.security.EkycProvider;
import vn.homecare.carerecord.service.VisitService;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

/** VisitService implementation. */
@Service
public class VisitServiceImpl implements VisitService {

    @Value("${homecare.no-show.grace-period-seconds:1800}")
    private int noShowGracePeriodSeconds;

    private final VisitRepository visitRepository;
    private final VisitMapper visitMapper;
    private final TaskLogRepository taskLogRepository;
    private final TaskLogMapper taskLogMapper;
    private final VitalSignsRepository vitalSignsRepository;
    private final VitalSignsMapper vitalSignsMapper;
    private final MedicationLogRepository medicationLogRepository;
    private final MedicationLogMapper medicationLogMapper;
    private final CareNoteRepository careNoteRepository;
    private final CareNoteMapper careNoteMapper;
    private final VisitReportRepository visitReportRepository;
    private final VisitReportMapper visitReportMapper;
    private final VisitPhotoRepository visitPhotoRepository;
    private final LocationPingRepository locationPingRepository;
    private final OutboxEventRecorder outboxRecorder;
    private final CaregiverProfileClient caregiverClient;
    private final CustomerCareRecipientClient customerClient;
    private final ShiftClient shiftClient;
    private final ObjectStorageClient objectStorageClient;
    private final CheckInCodeRepository checkInCodeRepository;
    private final EkycProvider ekycProvider;
    private final VitalThresholdsRepository thresholdsRepository;

    public VisitServiceImpl(
            VisitRepository visitRepository,
            VisitMapper visitMapper,
            TaskLogRepository taskLogRepository,
            TaskLogMapper taskLogMapper,
            VitalSignsRepository vitalSignsRepository,
            VitalSignsMapper vitalSignsMapper,
            MedicationLogRepository medicationLogRepository,
            MedicationLogMapper medicationLogMapper,
            CareNoteRepository careNoteRepository,
            CareNoteMapper careNoteMapper,
            VisitReportRepository visitReportRepository,
            VisitReportMapper visitReportMapper,
            VisitPhotoRepository visitPhotoRepository,
            LocationPingRepository locationPingRepository,
            OutboxEventRecorder outboxRecorder,
            CaregiverProfileClient caregiverClient,
            CustomerCareRecipientClient customerClient,
            ShiftClient shiftClient,
            ObjectStorageClient objectStorageClient,
            CheckInCodeRepository checkInCodeRepository,
            EkycProvider ekycProvider,
            VitalThresholdsRepository thresholdsRepository) {
        this.visitRepository = visitRepository;
        this.visitMapper = visitMapper;
        this.taskLogRepository = taskLogRepository;
        this.taskLogMapper = taskLogMapper;
        this.vitalSignsRepository = vitalSignsRepository;
        this.vitalSignsMapper = vitalSignsMapper;
        this.medicationLogRepository = medicationLogRepository;
        this.medicationLogMapper = medicationLogMapper;
        this.careNoteRepository = careNoteRepository;
        this.careNoteMapper = careNoteMapper;
        this.visitReportRepository = visitReportRepository;
        this.visitReportMapper = visitReportMapper;
        this.visitPhotoRepository = visitPhotoRepository;
        this.locationPingRepository = locationPingRepository;
        this.outboxRecorder = outboxRecorder;
        this.caregiverClient = caregiverClient;
        this.customerClient = customerClient;
        this.shiftClient = shiftClient;
        this.objectStorageClient = objectStorageClient;
        this.checkInCodeRepository = checkInCodeRepository;
        this.ekycProvider = ekycProvider;
        this.thresholdsRepository = thresholdsRepository;
    }

    /** SHA-256 hash helper for check-in codes. */
    private static String sha256(String input) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private static final double CHECKIN_RADIUS_M = 200.0;

    private UUID accountId(Jwt jwt) {
        return CareRecordActor.accountId(jwt);
    }

    private boolean isCustomerOrElder(Jwt jwt) {
        return CareRecordActor.hasRole(jwt, "CUSTOMER") || CareRecordActor.hasRole(jwt, "ELDER");
    }

    private boolean isCaregiver(Jwt jwt) {
        return CareRecordActor.hasRole(jwt, "CAREGIVER");
    }

    /** Công thức Haversine: khoảng cách (m) giữa 2 tọa độ kinh độ/vĩ độ. */
    static double haversineMeters(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6_371_000.0;
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = Math.toRadians(lat2 - lat1);
        double dLambda = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dPhi / 2) * Math.sin(dPhi / 2)
                + Math.cos(phi1) * Math.cos(phi2) * Math.sin(dLambda / 2) * Math.sin(dLambda / 2);
        return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private void requireWithinGpsRadius(Double lat, Double lng, Double targetLat, Double targetLng) {
        if (targetLat == null || targetLng == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "TARGET_COORDINATES_MISSING", "Thiếu tọa độ đích của địa chỉ chăm sóc");
        }
        if (lat == null || lng == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "GPS_COORDINATES_REQUIRED", "Tọa độ GPS là bắt buộc cho check-in");
        }
        if (haversineMeters(lat, lng, targetLat, targetLng) > CHECKIN_RADIUS_M) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "GPS_OUT_OF_RADIUS", "Vị trí check-in nằm ngoài bán kính 200m");
        }
    }

    private UUID resolveCaregiverId(Jwt jwt) {
        try {
            return caregiverClient.resolveCaregiverId(accountId(jwt));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "CAREGIVER_SERVICE_UNAVAILABLE",
                    "Không thể tra cứu caregiver từ caregiver-service");
        }
    }

    private void requireCaregiverOwnsShift(Jwt jwt, UUID shiftId) {
        Visit visit = visitRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SHIFT_NOT_ASSIGNED_TO_YOU", "Ca chưa được giao cho bạn"));
        UUID caregiverId = resolveCaregiverId(jwt);
        if (!visit.getCaregiverId().equals(caregiverId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "SHIFT_NOT_ASSIGNED_TO_YOU", "Ca không được giao cho bạn");
        }
    }

    private void requireCaregiverOwnsVisit(Jwt jwt, UUID visitId) {
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));
        UUID caregiverId = resolveCaregiverId(jwt);
        if (!visit.getCaregiverId().equals(caregiverId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "VISIT_NOT_ASSIGNED_TO_YOU", "Ca không được giao cho bạn");
        }
    }

    private void requireCareRecipientOwned(Jwt jwt, UUID careRecipientId) {
        if (isCustomerOrElder(jwt)) {
            CareContextResponse ctx = customerClient.checkOwnership(careRecipientId);
            if (ctx == null || !ctx.customerAccountId().equals(accountId(jwt))) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN,
                        "CARE_RECIPIENT_NOT_OWNED",
                        "Tài khoản không phải chủ/giám hộ của người được chăm sóc " + careRecipientId);
            }
        }
    }

    private UUID resolveCareRecipientId(UUID shiftId) {
        try {
            var shift = shiftClient.getShift(shiftId);
            if (shift == null || shift.careRecipientId() == null) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca");
            }
            return shift.careRecipientId();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SHIFT_SERVICE_UNAVAILABLE",
                    "Không thể tra cứu ca từ booking-service");
        }
    }

    private void requireCareRecipientOwnedByShift(Jwt jwt, UUID shiftId) {
        if (isCustomerOrElder(jwt)) {
            requireCareRecipientOwned(jwt, resolveCareRecipientId(shiftId));
        }
    }

    @Override
    @Transactional
    public VisitResponse enRoute(Jwt jwt, UUID shiftId, EnRouteRequest request) {
        requireCaregiverOwnsShift(jwt, shiftId);
        Visit visit = visitRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SHIFT_NOT_ASSIGNED_TO_YOU", "Ca chưa được giao cho bạn"));
        visit.setEnRouteAt(Instant.now());
        visit.setStatus(VisitStatus.EN_ROUTE);
        visitRepository.save(visit);

        outboxRecorder.record("Visit", visit.getId(), "visit.en-route", visitMapper.toResponse(visit));

        return visitMapper.toResponse(visit);
    }

    @Override
    @Transactional
    public void locationPing(Jwt jwt, UUID shiftId, LocationPingRequest request) {
        requireCaregiverOwnsShift(jwt, shiftId);
        Visit visit = visitRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca"));

        String locationJson =
                String.format("{\"type\":\"Point\",\"coordinates\":[%s,%s]}", request.lat(), request.lng());
        LocationPing ping = new LocationPing(
                UUID.randomUUID(), shiftId, visit.getCaregiverId(), locationJson, request.recordedAt());
        locationPingRepository.save(ping);

        outboxRecorder.record(
                "Visit",
                visit.getId(),
                "visit.location-ping",
                new LocationPingResponse(
                        ping.getId(),
                        ping.getShiftId(),
                        ping.getCaregiverId(),
                        request.lat(),
                        request.lng(),
                        ping.getRecordedAt()));
    }

    @Override
    @Transactional
    public VisitResponse checkIn(Jwt jwt, UUID shiftId, CheckInRequest request) {
        requireCaregiverOwnsShift(jwt, shiftId);
        Visit visit = visitRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SHIFT_NOT_ASSIGNED_TO_YOU", "Ca chưa được giao cho bạn"));

        if (visit.getIdempotencyKey() != null
                && visit.getIdempotencyKey().equals(request.deviceTime().toString())) {
            return visitMapper.toResponse(visit);
        }
        if (visit.getStatus() != VisitStatus.SCHEDULED
                && visit.getStatus() != VisitStatus.EN_ROUTE
                && visit.getStatus() != VisitStatus.NO_SHOW) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "VISIT_NOT_CHECKABLE", "Ca đã check-in, đã kết thúc hoặc đã hủy");
        }

        CheckInMethod method = CheckInMethod.valueOf(request.checkinMethod());
        // CODE is the fallback when GPS is lost (US-08-002): the family's one-time code replaces position and selfie.
        if (method != CheckInMethod.CODE) {
            if (request.faceImageKey() == null || request.faceImageKey().isBlank()) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST, "FACE_IMAGE_REQUIRED", "Cần ảnh selfie để check-in bằng GPS");
            }
            UUID careRecipientId =
                    visit.getCareRecipientId() != null ? visit.getCareRecipientId() : resolveCareRecipientId(shiftId);
            CareContextResponse careContext = customerClient.checkOwnership(careRecipientId);
            requireWithinGpsRadius(
                    request.lat(),
                    request.lng(),
                    careContext == null ? null : careContext.latitude(),
                    careContext == null ? null : careContext.longitude());
        }

        // Check-in code verification for CODE method
        if (method == CheckInMethod.CODE) {
            if (request.sixDigitCode() == null || request.sixDigitCode().isBlank()) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "CHECKIN_CODE_REQUIRED", "Mã check-in là bắt buộc");
            }
            CheckInCode code = checkInCodeRepository
                    .findByShiftId(shiftId)
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.BAD_REQUEST, "CHECKIN_CODE_NOT_FOUND", "Mã check-in không tồn tại"));
            if (code.getExpiresAt().isBefore(Instant.now())) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "CHECKIN_CODE_EXPIRED", "Mã check-in đã hết hạn");
            }
            String providedHash = sha256(request.sixDigitCode());
            if (!code.getCodeHash().equals(providedHash)) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST, "CHECKIN_CODE_INVALID", "Mã check-in không chính xác");
            }
            code.touch();
            checkInCodeRepository.save(code);
        }

        // EkycProvider face score check
        Double faceScore = null;
        if (request.faceImageKey() != null && !request.faceImageKey().isBlank()) {
            faceScore = ekycProvider.verifyFace(request.faceImageKey());
            if (faceScore < 0.8) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN, "FACE_MISMATCH", "Điểm khớp khuôn mặt thấp hơn ngưỡng quy định");
            }
        }
        visit.setFaceMatchScore(faceScore != null ? java.math.BigDecimal.valueOf(faceScore) : null);
        visit.setCheckinAt(Instant.now());
        visit.setCheckinMethod(method);
        visit.setLateMinutes(
                visit.getScheduledStart() == null
                        ? 0
                        : (int) Math.max(
                                0,
                                java.time.Duration.between(visit.getScheduledStart(), visit.getCheckinAt())
                                        .toMinutes()));
        visit.setIdempotencyKey(request.deviceTime().toString());
        visit.setStatus(VisitStatus.CHECKED_IN);
        visitRepository.save(visit);

        outboxRecorder.record("Visit", visit.getId(), "care.checked-in", visitMapper.toResponse(visit));

        return visitMapper.toResponse(visit);
    }

    @Override
    @Transactional
    public CheckInCodeResponse getCheckInCode(Jwt jwt, UUID shiftId) {
        Visit visit = visitRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca"));

        if (isCaregiver(jwt)) {
            requireCaregiverOwnsShift(jwt, shiftId);
        } else {
            requireCareRecipientOwnedByShift(jwt, shiftId);
        }

        java.security.SecureRandom random = new java.security.SecureRandom();
        int code = 100000 + random.nextInt(900000);
        String codeStr = String.valueOf(code);
        String codeHash = sha256(codeStr);
        Instant expiresAt = Instant.now().plusSeconds(300);
        checkInCodeRepository.save(new CheckInCode(shiftId, codeHash, expiresAt));
        return new CheckInCodeResponse(codeStr, expiresAt);
    }

    @Override
    @Transactional
    public VisitResponse checkOut(Jwt jwt, UUID visitId, CheckOutRequest request) {
        requireCaregiverOwnsVisit(jwt, visitId);
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        if (visit.getStatus() != VisitStatus.CHECKED_IN) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "VISIT_NOT_CHECKED_IN", "Chỉ check-out được ca đang diễn ra");
        }

        VisitReport report = new VisitReport(
                UUID.randomUUID(), visit, request.summary() != null ? request.summary() : "", Instant.now());
        visitReportRepository.save(report);

        visit.setCheckoutAt(Instant.now());
        visit.setDeviceTime(request.deviceTime());
        visit.setStatus(VisitStatus.CHECKED_OUT);
        visitRepository.save(visit);

        outboxRecorder.record("VisitReport", report.getId(), "care.report-ready", visitReportMapper.toResponse(report));
        outboxRecorder.record("Visit", visit.getId(), "care.checked-out", visitMapper.toResponse(visit));

        return visitMapper.toResponse(visit);
    }

    @Override
    @Transactional
    public TaskLogResponse updateTaskLog(Jwt jwt, UUID visitId, UpdateTaskLogRequest request) {
        requireCaregiverOwnsVisit(jwt, visitId);
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        TaskLog taskLog = taskLogRepository
                .findByVisitIdAndCareTaskId(visitId, request.careTaskId())
                .orElseGet(() -> new TaskLog(
                        UUID.randomUUID(),
                        visit,
                        request.careTaskId(),
                        request.result(),
                        request.doneAt() != null ? request.doneAt() : Instant.now(),
                        request.reason(),
                        request.note()));

        taskLogMapper.updateFromRequest(request, taskLog);
        if (taskLog.getDoneAt() == null) {
            taskLog.setDoneAt(Instant.now());
        }
        taskLogRepository.save(taskLog);

        outboxRecorder.record("TaskLog", taskLog.getId(), "task-log.updated", taskLogMapper.toResponse(taskLog));

        return taskLogMapper.toResponse(taskLog);
    }

    @Override
    @Transactional
    public VitalSignsResponse recordVitalSigns(Jwt jwt, UUID visitId, RecordVitalSignsRequest request) {
        requireCaregiverOwnsVisit(jwt, visitId);
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        UUID careRecipientId = visit.getCareRecipientId() != null
                ? visit.getCareRecipientId()
                : resolveCareRecipientId(visit.getShiftId());

        VitalType type = VitalType.valueOf(request.vitalType());
        BigDecimal value;
        try {
            value = new BigDecimal(request.value());
        } catch (NumberFormatException e) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_VITAL_VALUE", "Giá trị chỉ số sinh tồn không hợp lệ");
        }

        AlertLevel alertLevel = evaluateAlertLevel(type, value, careRecipientId);

        VitalSigns vital = new VitalSigns(
                UUID.randomUUID(),
                visit,
                careRecipientId,
                type,
                request.value(),
                request.unit(),
                request.measuredAt() != null ? request.measuredAt() : Instant.now(),
                alertLevel);

        vitalSignsRepository.save(vital);

        if (alertLevel != AlertLevel.NORMAL) {
            outboxRecorder.record("VitalSigns", vital.getId(), "care.vital-alert", vitalSignsMapper.toResponse(vital));
        }

        return vitalSignsMapper.toResponse(vital);
    }

    private AlertLevel evaluateAlertLevel(VitalType type, BigDecimal value, UUID careRecipientId) {
        Optional<VitalThresholds> thresholds =
                thresholdsRepository.findByCareRecipientIdAndVitalType(careRecipientId, type);
        if (thresholds.isEmpty()) {
            return AlertLevel.NORMAL;
        }
        VitalThresholds t = thresholds.get();
        if (t.getDangerHigh() != null && value.compareTo(t.getDangerHigh()) > 0) {
            return AlertLevel.DANGER;
        }
        if (t.getDangerLow() != null && value.compareTo(t.getDangerLow()) < 0) {
            return AlertLevel.DANGER;
        }
        if (t.getWarnHigh() != null && value.compareTo(t.getWarnHigh()) > 0) {
            return AlertLevel.WARNING;
        }
        if (t.getWarnLow() != null && value.compareTo(t.getWarnLow()) < 0) {
            return AlertLevel.WARNING;
        }
        return AlertLevel.NORMAL;
    }

    @Override
    @Transactional
    public MedicationLogResponse recordMedication(Jwt jwt, UUID visitId, RecordMedicationRequest request) {
        requireCaregiverOwnsVisit(jwt, visitId);
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        MedicationLog med = new MedicationLog(
                UUID.randomUUID(),
                visit,
                request.prescriptionId(),
                request.medicationName(),
                request.dose(),
                MedicationRoute.valueOf(request.route()),
                request.givenAt() != null ? request.givenAt() : Instant.now(),
                request.lotNumber());

        medicationLogRepository.save(med);

        return medicationLogMapper.toResponse(med);
    }

    @Override
    @Transactional
    public PresignedUploadResponse createPhotoUpload(Jwt jwt, UUID visitId, CreatePhotoUploadRequest request) {
        requireCaregiverOwnsVisit(jwt, visitId);
        String fileKey = "photos/" + visitId + "/" + java.util.UUID.randomUUID() + ".jpg";
        String uploadUrl = objectStorageClient.presignedUploadUrl(fileKey);
        return new PresignedUploadResponse(uploadUrl, fileKey);
    }

    @Override
    @Transactional
    public CareNoteResponse createCareNote(Jwt jwt, UUID visitId, CreateCareNoteRequest request) {
        requireCaregiverOwnsVisit(jwt, visitId);
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        CareNote note = new CareNote(UUID.randomUUID(), visit, request.content(), request.isHandover());
        careNoteRepository.save(note);

        return careNoteMapper.toResponse(note);
    }

    @Override
    @Transactional
    public VisitReportResponse checkOutReport(Jwt jwt, UUID visitId, CheckOutRequest request) {
        checkOut(jwt, visitId, request);
        VisitReport report = visitReportRepository
                .findByVisitId(visitId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "REPORT_NOT_FOUND", "Không tìm thấy báo cáo ca"));
        return visitReportMapper.toResponse(report);
    }

    @Override
    @Transactional
    public VisitResponse refuseService(Jwt jwt, UUID visitId, ServiceRefusalRequest request) {
        requireCaregiverOwnsVisit(jwt, visitId);
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        visit.setStatus(VisitStatus.CANCELLED);
        visitRepository.save(visit);

        return visitMapper.toResponse(visit);
    }

    @Override
    @Transactional
    public AbuseReportResponse reportAbuse(Jwt jwt, UUID visitId, AbuseReportRequest request) {
        requireCaregiverOwnsVisit(jwt, visitId);
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        AbuseReportResponse response = new AbuseReportResponse(UUID.randomUUID(), visitId, "RECEIVED", Instant.now());

        outboxRecorder.record("AbuseReport", response.id(), "abuse-report.submitted", response);

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocationPingResponse> getLocationPings(Jwt jwt, UUID shiftId) {
        Visit visit = visitRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca"));

        if (isCaregiver(jwt)) {
            requireCaregiverOwnsShift(jwt, shiftId);
        } else {
            requireCareRecipientOwnedByShift(jwt, shiftId);
        }

        return locationPingRepository.findByShiftIdOrderByRecordedAtDesc(shiftId).stream()
                .map(p -> new LocationPingResponse(
                        p.getId(),
                        p.getShiftId(),
                        p.getCaregiverId(),
                        extractLat(p.getLocation()),
                        extractLng(p.getLocation()),
                        p.getRecordedAt()))
                .collect(Collectors.toList());
    }

    private Double extractLat(String locationJson) {
        try {
            return Double.parseDouble(locationJson.replaceAll(".*\"coordinates\":\\[([^,\\]]+).*$", "$1"));
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    @Transactional
    public void handleDispatchAssigned(UUID shiftId, UUID caregiverId, UUID careRecipientId) {
        Optional<Visit> existing = visitRepository.findByShiftId(shiftId);
        if (existing.isPresent()) {
            reassign(existing.get(), caregiverId);
            return;
        }
        Instant scheduledStart = null;
        try {
            ShiftSnapshot shift = shiftClient.getShift(shiftId);
            if (shift != null) {
                if (careRecipientId == null) {
                    careRecipientId = shift.careRecipientId();
                }
                scheduledStart = shift.startAt();
            }
        } catch (Exception ignored) {
            // shift service unavailable; continue with null values
        }
        Visit visit = new Visit(UUID.randomUUID(), shiftId, caregiverId, 1, VisitStatus.SCHEDULED);
        visit.setCareRecipientId(careRecipientId);
        visit.setScheduledStart(scheduledStart);
        visitRepository.save(visit);
    }

    /** A replacement caregiver takes over the visit as long as nobody has checked in yet. */
    private void reassign(Visit visit, UUID caregiverId) {
        if (visit.getCheckinAt() != null
                || visit.getCaregiverId().equals(caregiverId)
                || visit.getStatus() == VisitStatus.CANCELLED) {
            return;
        }
        visit.setCaregiverId(caregiverId);
        visit.setEnRouteAt(null);
        visit.setStatus(VisitStatus.SCHEDULED);
        visitRepository.save(visit);
    }

    @Override
    @Transactional
    public int detectAndMarkNoShows() {
        Instant cutoff = Instant.now().minusSeconds(noShowGracePeriodSeconds);
        List<Visit> overdueScheduled =
                visitRepository.findByStatusAndCheckinAtIsNullAndScheduledStartBefore(VisitStatus.SCHEDULED, cutoff);
        List<Visit> overdueEnRoute =
                visitRepository.findByStatusAndCheckinAtIsNullAndScheduledStartBefore(VisitStatus.EN_ROUTE, cutoff);
        List<Visit> overdue = new java.util.ArrayList<>();
        overdue.addAll(overdueScheduled);
        overdue.addAll(overdueEnRoute);
        int count = 0;
        for (Visit visit : overdue) {
            visit.setStatus(VisitStatus.NO_SHOW);
            visitRepository.save(visit);
            outboxRecorder.record(
                    "Visit",
                    visit.getId(),
                    "care.no-show-detected",
                    new NoShowDetectedResponse(visit.getId(), visit.getShiftId(), visit.getCareRecipientId()));
            count++;
        }
        return count;
    }

    private Double extractLng(String locationJson) {
        try {
            return Double.parseDouble(locationJson.replaceAll(".*\"coordinates\":\\[[^,]+,\\s*([^\\]]+)\\]?.*$", "$1"));
        } catch (Exception e) {
            return null;
        }
    }
}
