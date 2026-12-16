package vn.homecare.incident.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.incident.dto.request.*;
import vn.homecare.incident.dto.response.*;
import vn.homecare.incident.entity.*;
import vn.homecare.incident.mapper.*;
import vn.homecare.incident.repository.*;
import vn.homecare.incident.service.IncidentService;

/** IncidentService implementation. */
@Service
public class IncidentServiceImpl implements IncidentService {

    private final IncidentRepository incidentRepository;
    private final IncidentActionRepository incidentActionRepository;
    private final IncidentReportRepository incidentReportRepository;
    private final IncidentMapper incidentMapper;
    private final IncidentActionMapper incidentActionMapper;
    private final OutboxEventRecorder outboxRecorder;

    public IncidentServiceImpl(
            IncidentRepository incidentRepository,
            IncidentActionRepository incidentActionRepository,
            IncidentReportRepository incidentReportRepository,
            IncidentMapper incidentMapper,
            IncidentActionMapper incidentActionMapper,
            OutboxEventRecorder outboxRecorder) {
        this.incidentRepository = incidentRepository;
        this.incidentActionRepository = incidentActionRepository;
        this.incidentReportRepository = incidentReportRepository;
        this.incidentMapper = incidentMapper;
        this.incidentActionMapper = incidentActionMapper;
        this.outboxRecorder = outboxRecorder;
    }

    @Override
    @Transactional
    public IncidentResponse raiseSos(RaiseSosRequest request) {
        Incident incident = new Incident(
                UUID.randomUUID(),
                generateIncidentCode(),
                IncidentType.valueOf(request.incidentType()),
                IncidentPriority.valueOf(request.priority()),
                IncidentStatus.OPEN,
                UUID.randomUUID()); // reporter from context in real app

        incident.setSilent(request.silent());
        incident.setAtHospital(request.atHospital());
        String locationJson = request.lat() != null && request.lng() != null
                ? String.format("{\"type\":\"Point\",\"coordinates\":[%s,%s]}", request.lat(), request.lng())
                : null;
        incident.setLocation(locationJson);
        incidentRepository.save(incident);

        outboxRecorder.record("Incident", incident.getId(), "incident.sos-raised", incidentMapper.toResponse(incident));

        return incidentMapper.toResponse(incident);
    }

    @Override
    @Transactional
    public IncidentResponse reportIncident(ReportIncidentRequest request) {
        Incident incident = new Incident(
                UUID.randomUUID(),
                generateIncidentCode(),
                IncidentType.valueOf(request.incidentType()),
                IncidentPriority.valueOf(request.priority()),
                IncidentStatus.OPEN,
                UUID.randomUUID()); // reporter from context

        incident.setShiftId(request.shiftId());
        incident.setCareRecipientId(request.careRecipientId());
        String locationJson = request.lat() != null && request.lng() != null
                ? String.format("{\"type\":\"Point\",\"coordinates\":[%s,%s]}", request.lat(), request.lng())
                : null;
        incident.setLocation(locationJson);
        incidentRepository.save(incident);

        return incidentMapper.toResponse(incident);
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncidentSummaryResponse> searchIncidents(IncidentSearchRequest request) {
        List<Incident> incidents;
        if (request.status() != null) {
            incidents = incidentRepository.findByStatus(IncidentStatus.valueOf(request.status()));
        } else {
            incidents = incidentRepository.findAll();
        }
        return incidents.stream().map(incidentMapper::toSummary).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public IncidentDetailResponse getIncident(UUID incidentId) {
        Incident incident = incidentRepository
                .findById(incidentId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "INCIDENT_NOT_FOUND", "Không tìm thấy sự cố"));

        List<IncidentActionResponse> actions =
                incidentActionRepository.findByIncidentIdOrderByCreatedAtAsc(incidentId).stream()
                        .map(incidentActionMapper::toResponse)
                        .collect(Collectors.toList());

        return incidentMapper.toDetail(incident);
    }

    @Override
    @Transactional
    public IncidentActionResponse addAction(UUID incidentId, AddIncidentActionRequest request) {
        Incident incident = incidentRepository
                .findById(incidentId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "INCIDENT_NOT_FOUND", "Không tìm thấy sự cảnh"));

        if (incident.getStatus() == IncidentStatus.CLOSED) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INCIDENT_CLOSED", "Sự cố đã đóng, không thể thêm hành động");
        }

        IncidentAction action = new IncidentAction(
                UUID.randomUUID(), incident, UUID.randomUUID(), request.actionType(), request.note());
        incidentActionRepository.save(action);

        return incidentActionMapper.toResponse(action);
    }

    @Override
    @Transactional
    public IncidentResponse closeIncident(UUID incidentId, CloseIncidentRequest request) {
        Incident incident = incidentRepository
                .findById(incidentId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "INCIDENT_NOT_FOUND", "Không tìm thấy sự cố"));

        incident.setStatus(IncidentStatus.CLOSED);
        incident.setClosedAt(Instant.now());
        incidentRepository.save(incident);

        outboxRecorder.record("Incident", incident.getId(), "incident.closed", incidentMapper.toResponse(incident));

        return incidentMapper.toResponse(incident);
    }

    @Override
    @Transactional(readOnly = true)
    public IncidentReportResponse getIncidentReport(UUID incidentId) {
        // Simplified - would load IncidentReport entity
        return new IncidentReportResponse(
                UUID.randomUUID(),
                incidentId,
                "Báo cáo sự cố đã được khóa sau khi đóng.",
                Instant.now(),
                Instant.now());
    }

    private String generateIncidentCode() {
        return "INC-" + System.currentTimeMillis() % 1000000;
    }
}
