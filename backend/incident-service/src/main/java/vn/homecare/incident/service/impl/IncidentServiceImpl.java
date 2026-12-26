package vn.homecare.incident.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.incident.client.CaregiverProfileClient;
import vn.homecare.incident.client.CustomerCareRecipientClient;
import vn.homecare.incident.client.dto.CareContextResponse;
import vn.homecare.incident.dto.request.*;
import vn.homecare.incident.dto.response.*;
import vn.homecare.incident.entity.*;
import vn.homecare.incident.mapper.*;
import vn.homecare.incident.repository.*;
import vn.homecare.incident.security.IncidentActor;
import vn.homecare.incident.service.IncidentService;

/** SOS + sự cố (API-SV14-001→007). */
@Service
public class IncidentServiceImpl implements IncidentService {

    private final IncidentRepository incidentRepository;
    private final IncidentActionRepository incidentActionRepository;
    private final IncidentReportRepository incidentReportRepository;
    private final IncidentMapper incidentMapper;
    private final IncidentActionMapper incidentActionMapper;
    private final OutboxEventRecorder outboxRecorder;
    private final CaregiverProfileClient caregiverClient;
    private final CustomerCareRecipientClient customerClient;

    public IncidentServiceImpl(
            IncidentRepository incidentRepository,
            IncidentActionRepository incidentActionRepository,
            IncidentReportRepository incidentReportRepository,
            IncidentMapper incidentMapper,
            IncidentActionMapper incidentActionMapper,
            OutboxEventRecorder outboxRecorder,
            CaregiverProfileClient caregiverClient,
            CustomerCareRecipientClient customerClient) {
        this.incidentRepository = incidentRepository;
        this.incidentActionRepository = incidentActionRepository;
        this.incidentReportRepository = incidentReportRepository;
        this.incidentMapper = incidentMapper;
        this.incidentActionMapper = incidentActionMapper;
        this.outboxRecorder = outboxRecorder;
        this.caregiverClient = caregiverClient;
        this.customerClient = customerClient;
    }

    private UUID accountId(Jwt jwt) {
        return IncidentActor.accountId(jwt);
    }

    private boolean isCustomerOrElder(Jwt jwt) {
        return IncidentActor.hasRole(jwt, "CUSTOMER") || IncidentActor.hasRole(jwt, "ELDER");
    }

    private boolean isCaregiver(Jwt jwt) {
        return IncidentActor.hasRole(jwt, "CAREGIVER");
    }

    private boolean isOwnedByAccount(UUID careRecipientId, Jwt jwt) {
        try {
            CareContextResponse ctx = customerClient.checkOwnership(careRecipientId);
            return ctx != null && ctx.customerAccountId().equals(accountId(jwt));
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isDispatcher(Jwt jwt) {
        return IncidentActor.hasRole(jwt, "DISPATCHER");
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

    private void requireCaregiverExists(Jwt jwt) {
        if (isCaregiver(jwt)) {
            try {
                caregiverClient.resolveCaregiverId(accountId(jwt));
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                throw new BusinessException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "CAREGIVER_SERVICE_UNAVAILABLE",
                        "Không thể tra cứu caregiver từ caregiver-service");
            }
        }
    }

    @Override
    @Transactional
    public IncidentResponse raiseSos(Jwt jwt, RaiseSosRequest request) {
        requireCaregiverExists(jwt);

        Incident incident = new Incident(
                UUID.randomUUID(),
                generateIncidentCode(),
                IncidentType.valueOf(request.incidentType()),
                IncidentPriority.valueOf(request.priority()),
                IncidentStatus.OPEN,
                accountId(jwt));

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
    public IncidentResponse reportIncident(Jwt jwt, ReportIncidentRequest request) {
        requireCaregiverExists(jwt);
        requireCareRecipientOwned(jwt, request.careRecipientId());

        Incident incident = new Incident(
                UUID.randomUUID(),
                generateIncidentCode(),
                IncidentType.valueOf(request.incidentType()),
                IncidentPriority.valueOf(request.priority()),
                IncidentStatus.OPEN,
                accountId(jwt));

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
    public List<IncidentSummaryResponse> searchIncidents(Jwt jwt, IncidentSearchRequest request) {
        List<Incident> incidents;
        if (isCustomerOrElder(jwt)) {
            incidents = incidentRepository.findAll().stream()
                    .filter(i -> i.getCareRecipientId() != null && isOwnedByAccount(i.getCareRecipientId(), jwt))
                    .collect(Collectors.toList());
            if (request.status() != null) {
                incidents = incidents.stream()
                        .filter(i -> i.getStatus() == IncidentStatus.valueOf(request.status()))
                        .collect(Collectors.toList());
            }
        } else if (request.status() != null) {
            incidents = incidentRepository.findByStatus(IncidentStatus.valueOf(request.status()));
        } else {
            incidents = incidentRepository.findAll();
        }
        return incidents.stream().map(incidentMapper::toSummary).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public IncidentDetailResponse getIncident(Jwt jwt, UUID incidentId) {
        Incident incident = incidentRepository
                .findById(incidentId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "INCIDENT_NOT_FOUND", "Không tìm thấy sự cố"));

        if (isCustomerOrElder(jwt) && incident.getCareRecipientId() != null) {
            requireCareRecipientOwned(jwt, incident.getCareRecipientId());
        }

        List<IncidentActionResponse> actions =
                incidentActionRepository.findByIncidentIdOrderByCreatedAtAsc(incidentId).stream()
                        .map(incidentActionMapper::toResponse)
                        .collect(Collectors.toList());

        return incidentMapper.toDetail(incident);
    }

    @Override
    @Transactional
    public IncidentActionResponse addAction(Jwt jwt, UUID incidentId, AddIncidentActionRequest request) {
        if (!isCaregiver(jwt) && !isDispatcher(jwt)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "INSUFFICIENT_ROLE", "Chỉ CAREGIVER hoặc DISPATCHER được thêm hành động");
        }
        requireCaregiverExists(jwt);

        Incident incident = incidentRepository
                .findById(incidentId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "INCIDENT_NOT_FOUND", "Không tìm thấy sự cố"));

        if (incident.getStatus() == IncidentStatus.CLOSED) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INCIDENT_CLOSED", "Sự cố đã đóng, không thể thêm hành động");
        }

        IncidentAction action =
                new IncidentAction(UUID.randomUUID(), incident, accountId(jwt), request.actionType(), request.note());
        incidentActionRepository.save(action);

        return incidentActionMapper.toResponse(action);
    }

    @Override
    @Transactional
    public IncidentResponse closeIncident(Jwt jwt, UUID incidentId, CloseIncidentRequest request) {
        if (!isDispatcher(jwt)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "INSUFFICIENT_ROLE", "Chỉ DISPATCHER được đóng sự cố");
        }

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
    public IncidentReportResponse getIncidentReport(Jwt jwt, UUID incidentId) {
        Incident incident = incidentRepository
                .findById(incidentId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "INCIDENT_NOT_FOUND", "Không tìm thấy sự cố"));

        if (isCustomerOrElder(jwt) && incident.getCareRecipientId() != null) {
            requireCareRecipientOwned(jwt, incident.getCareRecipientId());
        }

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
