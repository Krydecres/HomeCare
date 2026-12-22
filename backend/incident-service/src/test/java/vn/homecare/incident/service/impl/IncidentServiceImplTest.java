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
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.incident.client.CaregiverProfileClient;
import vn.homecare.incident.client.CustomerCareRecipientClient;
import vn.homecare.incident.client.dto.CaregiverIdResponse;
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
    private OutboxEventRecorder outboxRecorder;

    @Mock
    private CaregiverProfileClient caregiverClient;

    @Mock
    private CustomerCareRecipientClient customerClient;

    private IncidentServiceImpl service;

    private final UUID incidentId = UUID.randomUUID();
    private final UUID reporterId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();
    private final Jwt customerJwt = mockJwt("CUSTOMER", accountId);
    private final Jwt caregiverJwt = mockJwt("CAREGIVER", accountId);

    @BeforeEach
    void setUp() {
        service = new IncidentServiceImpl(
                incidentRepository,
                incidentActionRepository,
                incidentReportRepository,
                incidentMapper,
                incidentActionMapper,
                outboxRecorder,
                caregiverClient,
                customerClient);
    }

    private static Jwt mockJwt(String role, UUID subject) {
        Jwt jwt = mock(Jwt.class);
        when(jwt.getSubject()).thenReturn(subject.toString());
        when(jwt.getClaimAsString("accountId")).thenReturn(subject.toString());
        java.util.Map<String, Object> claims = new java.util.HashMap<>();
        claims.put("roles", java.util.List.of(role));
        claims.put("accountId", subject.toString());
        when(jwt.getClaims()).thenReturn(claims);
        return jwt;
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

        when(caregiverClient.resolveCaregiverId(accountId)).thenReturn(new CaregiverIdResponse(UUID.randomUUID()));
        when(incidentRepository.save(any(Incident.class))).thenReturn(incident);
        when(incidentMapper.toResponse(any(Incident.class))).thenReturn(response);

        IncidentResponse result = service.raiseSos(caregiverJwt, request);

        assertThat(result).isEqualTo(response);
        verify(incidentRepository).save(any(Incident.class));
        verify(outboxRecorder).record(any(), any(), any(), any());
    }

    @Test
    void addAction_shouldThrow400_whenIncidentClosed() {
        Incident closed = new Incident(
                incidentId, "INC-123", IncidentType.MEDICAL, IncidentPriority.P2, IncidentStatus.CLOSED, reporterId);
        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(closed));

        AddIncidentActionRequest request = new AddIncidentActionRequest("CHECK_PATIENT", null);

        assertThatThrownBy(() -> service.addAction(caregiverJwt, incidentId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(
                        ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void searchIncidents_shouldReturnList() {
        when(incidentRepository.findAll()).thenReturn(List.of());
        List<IncidentSummaryResponse> result =
                service.searchIncidents(customerJwt, new IncidentSearchRequest(null, null, null, null, null));
        assertThat(result).isEmpty();
    }
}
