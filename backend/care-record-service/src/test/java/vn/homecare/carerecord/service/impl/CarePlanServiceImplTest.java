package vn.homecare.carerecord.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.carerecord.client.CaregiverProfileClient;
import vn.homecare.carerecord.client.CustomerCareRecipientClient;
import vn.homecare.carerecord.client.ShiftClient;
import vn.homecare.carerecord.client.dto.CareContextResponse;
import vn.homecare.carerecord.client.dto.ShiftSnapshot;
import vn.homecare.carerecord.dto.request.ProposeCarePlanChangeRequest;
import vn.homecare.carerecord.dto.request.UpsertCarePlanRequest;
import vn.homecare.carerecord.dto.response.CarePlanResponse;
import vn.homecare.carerecord.entity.CarePlan;
import vn.homecare.carerecord.entity.CarePlanStatus;
import vn.homecare.carerecord.entity.CareTask;
import vn.homecare.carerecord.mapper.CarePlanMapper;
import vn.homecare.carerecord.repository.CarePlanRepository;
import vn.homecare.carerecord.repository.CareTaskRepository;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

/** Unit test for CarePlanServiceImpl. */
@ExtendWith(MockitoExtension.class)
class CarePlanServiceImplTest {

    @Mock
    private CarePlanRepository carePlanRepository;

    @Mock
    private CarePlanMapper carePlanMapper;

    @Mock
    private OutboxEventRecorder outboxRecorder;

    @Mock
    private CustomerCareRecipientClient customerClient;

    @Mock
    private CaregiverProfileClient caregiverClient;

    @Mock
    private ShiftClient shiftClient;

    @Mock
    private CareTaskRepository careTaskRepository;

    private CarePlanServiceImpl service;

    private final UUID careRecipientId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();
    private final Jwt customerJwt = mockJwt("CUSTOMER", accountId);
    private final Jwt caregiverJwt = mockJwt("CAREGIVER", UUID.randomUUID());

    @BeforeEach
    void setUp() {
        service = new CarePlanServiceImpl(
                carePlanRepository,
                carePlanMapper,
                outboxRecorder,
                customerClient,
                caregiverClient,
                shiftClient,
                careTaskRepository);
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
    void getCarePlan_shouldReturnPlan_whenCustomerOwns() {
        CarePlan plan = new CarePlan(careRecipientId, 1, CarePlanStatus.ACTIVE, Instant.now());
        CarePlanResponse response = new CarePlanResponse(careRecipientId, 1, "ACTIVE", null);

        when(customerClient.checkOwnership(careRecipientId))
                .thenReturn(new CareContextResponse(
                        null, null, accountId, null, null, null, null, null, false, false, false, false, null, null,
                        null, null, null, null, false, null, null, null, null, null, null, null));
        when(carePlanRepository.findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId))
                .thenReturn(java.util.Optional.of(plan));
        when(carePlanMapper.toResponse(plan)).thenReturn(response);

        when(careTaskRepository.findByCarePlanIdAndCarePlanVersion(careRecipientId, 1))
                .thenReturn(java.util.List.of());
        CarePlanResponse result = service.getCarePlan(customerJwt, careRecipientId, null);

        assertThat(result).isEqualTo(response);
        verify(customerClient).checkOwnership(careRecipientId);
        verify(carePlanRepository).findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId);
    }

    @Test
    void getCarePlan_shouldThrow403_whenCustomerDoesNotOwn() {
        when(customerClient.checkOwnership(careRecipientId))
                .thenReturn(new CareContextResponse(
                        null,
                        null,
                        UUID.randomUUID(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        false,
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        false,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null));

        assertThatThrownBy(() -> service.getCarePlan(customerJwt, careRecipientId, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(
                        ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void getCarePlan_shouldRejectCaregiverWithoutAssignedShift() {
        UUID shiftId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        when(caregiverClient.resolveCaregiverId(any(UUID.class))).thenReturn(caregiverId);
        when(shiftClient.getShift(shiftId))
                .thenReturn(new ShiftSnapshot(
                        shiftId,
                        UUID.randomUUID(),
                        careRecipientId,
                        caregiverId,
                        "ASSIGNED",
                        Instant.now(),
                        Instant.now().plusSeconds(3600),
                        UUID.randomUUID()));

        assertThatThrownBy(() -> service.getCarePlan(caregiverJwt, careRecipientId, shiftId))
                .isInstanceOf(BusinessException.class)
                .satisfies(
                        ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(carePlanRepository, careTaskRepository);
    }

    @Test
    void getCarePlan_shouldReturnTasksToAssignedCaregiver() {
        UUID shiftId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        UUID caregiverAccountId = UUID.fromString(caregiverJwt.getSubject());
        CarePlan plan = new CarePlan(careRecipientId, 1, CarePlanStatus.ACTIVE, Instant.now());
        CareTask task = new CareTask(
                UUID.randomUUID(),
                careRecipientId,
                1,
                "Đo huyết áp",
                java.time.LocalTime.of(8, 0),
                true,
                "Ghi kết quả",
                false);
        when(caregiverClient.resolveCaregiverId(caregiverAccountId)).thenReturn(caregiverId);
        when(shiftClient.getShift(shiftId))
                .thenReturn(new ShiftSnapshot(
                        shiftId,
                        UUID.randomUUID(),
                        careRecipientId,
                        caregiverId,
                        "ASSIGNED",
                        Instant.now(),
                        Instant.now().plusSeconds(3600),
                        caregiverAccountId));
        when(carePlanRepository.findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId))
                .thenReturn(java.util.Optional.of(plan));
        when(carePlanMapper.toResponse(plan)).thenReturn(new CarePlanResponse(careRecipientId, 1, "ACTIVE", null));
        when(careTaskRepository.findByCarePlanIdAndCarePlanVersion(careRecipientId, 1))
                .thenReturn(java.util.List.of(task));

        CarePlanResponse response = service.getCarePlan(caregiverJwt, careRecipientId, shiftId);

        assertThat(response.tasks()).hasSize(1);
        assertThat(response.tasks().getFirst().name()).isEqualTo("Đo huyết áp");
    }

    @Test
    void upsertCarePlan_shouldCreateNewVersion_whenNoExistingPlan() {
        UpsertCarePlanRequest request = new UpsertCarePlanRequest(1, "DRAFT", null);
        CarePlan plan = new CarePlan(careRecipientId, 1, CarePlanStatus.DRAFT, null);
        CarePlanResponse response = new CarePlanResponse(careRecipientId, 1, "DRAFT", null);
        EventEnvelope<CarePlanResponse> envelope = mock(EventEnvelope.class);

        when(customerClient.checkOwnership(careRecipientId))
                .thenReturn(new CareContextResponse(
                        null, null, accountId, null, null, null, null, null, false, false, false, false, null, null,
                        null, null, null, null, false, null, null, null, null, null, null, null));
        when(carePlanRepository.findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId))
                .thenReturn(java.util.Optional.empty());
        when(carePlanMapper.toResponse(any())).thenReturn(response);
        when(outboxRecorder.record(any(), any(), any(), any())).thenReturn((EventEnvelope) envelope);

        CarePlanResponse result = service.upsertCarePlan(customerJwt, careRecipientId, request);

        assertThat(result).isEqualTo(response);
        verify(carePlanRepository).save(any(CarePlan.class));
        verify(outboxRecorder).record(any(), any(), any(), any());
    }

    @Test
    void proposeChange_shouldThrow403_whenNotCaregiver() {
        ProposeCarePlanChangeRequest request = new ProposeCarePlanChangeRequest(careRecipientId, 2, "change", null);

        assertThatThrownBy(() -> service.proposeChange(customerJwt, careRecipientId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(
                        ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void proposeChange_shouldThrow503_whenCaregiverServiceDown() {
        when(caregiverClient.resolveCaregiverId(any(UUID.class))).thenThrow(new RuntimeException("service down"));

        ProposeCarePlanChangeRequest request = new ProposeCarePlanChangeRequest(careRecipientId, 2, "change", null);

        assertThatThrownBy(() -> service.proposeChange(caregiverJwt, careRecipientId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex ->
                        assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}
