package vn.homecare.incident.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.incident.dto.request.*;
import vn.homecare.incident.dto.response.*;
import vn.homecare.incident.entity.*;
import vn.homecare.incident.mapper.*;
import vn.homecare.incident.repository.*;

/** Unit test for IncidentServiceImpl. */
@ExtendWith(MockitoExtension.class)
class IncidentServiceImplTest {

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private IncidentActionRepository incidentActionRepository;

    @Mock
    private IncidentReportRepository incidentReportRepository;

    @Mock
    private IncidentMapper incidentMapper;

    @Mock
    private IncidentActionMapper incidentActionMapper;

    @Mock
    private vn.homecare.common.outbox.OutboxEventRecorder outboxRecorder;

    private IncidentServiceImpl service;

    private final UUID incidentId = UUID.randomUUID();
    private final UUID reporterId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new IncidentServiceImpl(
                incidentRepository,
                incidentActionRepository,
                incidentReportRepository,
                incidentMapper,
                incidentActionMapper,
                outboxRecorder);
    }

    @Test
    void raiseSos_shouldSaveAndPublishEvent() {
        RaiseSosRequest request = new RaiseSosRequest("SOS", "P1", 10.0, 20.0, false, false, null);
        Incident incident = new Incident(
                incidentId, "INC-123", IncidentType.SOS, IncidentPriority.P1, IncidentStatus.OPEN, reporterId);
        IncidentResponse response = new IncidentResponse(
                incidentId,
                "INC-123",
                IncidentType.SOS,
                IncidentPriority.P1,
                IncidentStatus.OPEN,
                null,
                null,
                reporterId,
                10.0,
                20.0,
                false,
                false,
                null,
                Instant.now());

        when(incidentRepository.save(any(Incident.class))).thenReturn(incident);
        when(incidentMapper.toResponse(any(Incident.class))).thenReturn(response);

        IncidentResponse result = service.raiseSos(request);

        assertThat(result).isEqualTo(response);
        verify(incidentRepository).save(any(Incident.class));
        verify(outboxRecorder).record(any(), any(), any(), any());
    }

    @Test
    void addAction_shouldThrow_whenIncidentClosed() {
        Incident closed = new Incident(
                incidentId, "INC-123", IncidentType.MEDICAL, IncidentPriority.P2, IncidentStatus.CLOSED, reporterId);
        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(closed));

        AddIncidentActionRequest request = new AddIncidentActionRequest("CHECK_PATIENT", null);

        assertThatThrownBy(() -> service.addAction(incidentId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex ->
                        assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("INCIDENT_CLOSED"));
    }

    @Test
    void searchIncidents_shouldReturnList() {
        when(incidentRepository.findAll()).thenReturn(List.of());
        List<IncidentSummaryResponse> result =
                service.searchIncidents(new IncidentSearchRequest(null, null, null, null, null));
        assertThat(result).isEmpty();
    }
}
