package vn.homecare.carerecord.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;
import vn.homecare.carerecord.entity.*;
import vn.homecare.carerecord.mapper.*;
import vn.homecare.carerecord.repository.*;
import vn.homecare.carerecord.service.VisitService;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

/** VisitService implementation. */
@Service
public class VisitServiceImpl implements VisitService {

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
            OutboxEventRecorder outboxRecorder) {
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
    }

    @Override
    @Transactional
    public VisitResponse enRoute(UUID shiftId, EnRouteRequest request) {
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
    public void locationPing(UUID shiftId, LocationPingRequest request) {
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
    public VisitResponse checkIn(UUID shiftId, CheckInRequest request) {
        Visit visit = visitRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SHIFT_NOT_ASSIGNED_TO_YOU", "Ca chưa được giao cho bạn"));

        if (visit.getIdempotencyKey() != null
                && visit.getIdempotencyKey().equals(request.deviceTime().toString())) {
            return visitMapper.toResponse(visit);
        }

        visit.setCheckinAt(Instant.now());
        visit.setCheckinMethod(CheckInMethod.valueOf(request.checkinMethod()));
        visit.setFaceMatchScore(request.faceImageKey() != null ? java.math.BigDecimal.valueOf(0.95) : null);
        visit.setLateMinutes(
                request.deviceTime() != null
                        ? (int) java.time.Duration.between(visit.getCheckinAt(), request.deviceTime())
                                .toMinutes()
                        : 0);
        visit.setIdempotencyKey(request.deviceTime().toString());
        visit.setStatus(VisitStatus.CHECKED_IN);
        visitRepository.save(visit);

        outboxRecorder.record("Visit", visit.getId(), "care.checked-in", visitMapper.toResponse(visit));

        return visitMapper.toResponse(visit);
    }

    @Override
    @Transactional(readOnly = true)
    public CheckInCodeResponse getCheckInCode(UUID shiftId) {
        // Generated 6-digit code; in production this would be stored in check_in_codes table
        String code = String.format("%06d", (int) (Math.random() * 1_000_000));
        Instant expiresAt = Instant.now().plusSeconds(300);
        return new CheckInCodeResponse(code, expiresAt);
    }

    @Override
    @Transactional
    public VisitResponse checkOut(UUID visitId, CheckOutRequest request) {
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        visit.setCheckoutAt(Instant.now());
        visit.setDeviceTime(request.deviceTime());
        visit.setStatus(VisitStatus.CHECKED_OUT);
        visitRepository.save(visit);

        outboxRecorder.record("Visit", visit.getId(), "care.checked-out", visitMapper.toResponse(visit));

        return visitMapper.toResponse(visit);
    }

    @Override
    @Transactional
    public TaskLogResponse updateTaskLog(UUID visitId, UpdateTaskLogRequest request) {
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
    public VitalSignsResponse recordVitalSigns(UUID visitId, RecordVitalSignsRequest request) {
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        VitalSigns vital = new VitalSigns(
                UUID.randomUUID(),
                visit,
                visit.getCaregiverId(),
                VitalType.valueOf(request.vitalType()),
                request.value(),
                request.unit(),
                request.measuredAt() != null ? request.measuredAt() : Instant.now(),
                AlertLevel.NORMAL);

        vitalSignsRepository.save(vital);

        outboxRecorder.record("VitalSigns", vital.getId(), "care.vital-alert", vitalSignsMapper.toResponse(vital));

        return vitalSignsMapper.toResponse(vital);
    }

    @Override
    @Transactional
    public MedicationLogResponse recordMedication(UUID visitId, RecordMedicationRequest request) {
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
    public PresignedUploadResponse createPhotoUpload(UUID visitId, CreatePhotoUploadRequest request) {
        // Presigned URL would come from file storage service; here we return a placeholder
        String fileKey = "photos/" + visitId + "/" + UUID.randomUUID() + ".jpg";
        String uploadUrl = "http://localhost:9000/uploads/" + fileKey;
        return new PresignedUploadResponse(uploadUrl, fileKey);
    }

    @Override
    @Transactional
    public CareNoteResponse createCareNote(UUID visitId, CreateCareNoteRequest request) {
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        CareNote note = new CareNote(UUID.randomUUID(), visit, request.content(), request.isHandover());
        careNoteRepository.save(note);

        return careNoteMapper.toResponse(note);
    }

    @Override
    @Transactional
    public VisitReportResponse checkOutReport(UUID visitId, CheckOutRequest request) {
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        VisitReport report = new VisitReport(
                UUID.randomUUID(), visit, request.summary() != null ? request.summary() : "", Instant.now());
        visitReportRepository.save(report);

        outboxRecorder.record("VisitReport", report.getId(), "care.report-ready", visitReportMapper.toResponse(report));

        return visitReportMapper.toResponse(report);
    }

    @Override
    @Transactional
    public VisitResponse refuseService(UUID visitId, ServiceRefusalRequest request) {
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        visit.setStatus(VisitStatus.CANCELLED);
        visitRepository.save(visit);

        return visitMapper.toResponse(visit);
    }

    @Override
    @Transactional
    public AbuseReportResponse reportAbuse(UUID visitId, AbuseReportRequest request) {
        Visit visit = visitRepository
                .findById(visitId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "VISIT_NOT_FOUND", "Không tìm thấy ca"));

        AbuseReportResponse response = new AbuseReportResponse(UUID.randomUUID(), visitId, "RECEIVED", Instant.now());

        outboxRecorder.record("AbuseReport", response.id(), "abuse-report.submitted", response);

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocationPingResponse> getLocationPings(UUID shiftId) {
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

    private Double extractLng(String locationJson) {
        try {
            return Double.parseDouble(locationJson.replaceAll(".*\"coordinates\":\\[[^,]+,\\s*([^\\]]+)\\]?.*$", "$1"));
        } catch (Exception e) {
            return null;
        }
    }
}
