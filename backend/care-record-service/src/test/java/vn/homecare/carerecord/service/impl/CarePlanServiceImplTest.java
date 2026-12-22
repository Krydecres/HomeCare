package vn.homecare.carerecord.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.homecare.carerecord.dto.request.UpsertCarePlanRequest;
import vn.homecare.carerecord.dto.response.CarePlanResponse;
import vn.homecare.carerecord.entity.CarePlan;
import vn.homecare.carerecord.entity.CarePlanStatus;
import vn.homecare.carerecord.mapper.CarePlanMapper;
import vn.homecare.carerecord.repository.CarePlanRepository;
import vn.homecare.common.event.EventEnvelope;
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

    private CarePlanServiceImpl service;

    private final UUID careRecipientId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new CarePlanServiceImpl(carePlanRepository, carePlanMapper, outboxRecorder);
    }

    @Test
    void getCarePlan_shouldReturnPlan_whenExists() {
        CarePlan plan = new CarePlan(careRecipientId, 1, CarePlanStatus.ACTIVE, Instant.now());
        CarePlanResponse response = new CarePlanResponse(careRecipientId, 1, "ACTIVE", null);

        when(carePlanRepository.findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId))
                .thenReturn(java.util.Optional.of(plan));
        when(carePlanMapper.toResponse(plan)).thenReturn(response);

        CarePlanResponse result = service.getCarePlan(careRecipientId);

        assertThat(result).isEqualTo(response);
        verify(carePlanRepository).findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId);
    }

    @Test
    void upsertCarePlan_shouldCreateNewVersion_whenNoExistingPlan() {
        UpsertCarePlanRequest request = new UpsertCarePlanRequest(1, "DRAFT", null);
        CarePlan plan = new CarePlan(careRecipientId, 1, CarePlanStatus.DRAFT, null);
        CarePlanResponse response = new CarePlanResponse(careRecipientId, 1, "DRAFT", null);
        EventEnvelope<CarePlanResponse> envelope = mock(EventEnvelope.class);

        when(carePlanRepository.findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId))
                .thenReturn(java.util.Optional.empty());
        when(carePlanMapper.toResponse(any())).thenReturn(response);
        when(outboxRecorder.record(any(), any(), any(), any())).thenReturn((EventEnvelope) envelope);

        CarePlanResponse result = service.upsertCarePlan(careRecipientId, request);

        assertThat(result).isEqualTo(response);
        verify(carePlanRepository).save(any(CarePlan.class));
        verify(outboxRecorder).record(any(), any(), any(), any());
    }
}
