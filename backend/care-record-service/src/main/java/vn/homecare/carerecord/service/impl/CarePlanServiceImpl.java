package vn.homecare.carerecord.service.impl;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.carerecord.dto.request.ProposeCarePlanChangeRequest;
import vn.homecare.carerecord.dto.request.UpsertCarePlanRequest;
import vn.homecare.carerecord.dto.response.CarePlanProposalResponse;
import vn.homecare.carerecord.dto.response.CarePlanResponse;
import vn.homecare.carerecord.entity.CarePlan;
import vn.homecare.carerecord.entity.CarePlanStatus;
import vn.homecare.carerecord.mapper.CarePlanMapper;
import vn.homecare.carerecord.repository.CarePlanRepository;
import vn.homecare.carerecord.service.CarePlanService;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.outbox.OutboxEventRecorder;

/** CarePlanService implementation (NM-0262 style). */
@Service
public class CarePlanServiceImpl implements CarePlanService {

    private final CarePlanRepository carePlanRepository;
    private final CarePlanMapper carePlanMapper;
    private final OutboxEventRecorder outboxRecorder;

    public CarePlanServiceImpl(
            CarePlanRepository carePlanRepository, CarePlanMapper carePlanMapper, OutboxEventRecorder outboxRecorder) {
        this.carePlanRepository = carePlanRepository;
        this.carePlanMapper = carePlanMapper;
        this.outboxRecorder = outboxRecorder;
    }

    @Override
    @Transactional(readOnly = true)
    public CarePlanResponse getCarePlan(UUID careRecipientId) {
        CarePlan plan = carePlanRepository
                .findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId)
                .orElseThrow(() -> new vn.homecare.common.exception.BusinessException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "CARE_PLAN_NOT_FOUND",
                        "Không tìm thấy kế hoạch chăm sóc"));
        return carePlanMapper.toResponse(plan);
    }

    @Override
    @Transactional
    public CarePlanResponse upsertCarePlan(UUID careRecipientId, UpsertCarePlanRequest request) {
        int nextVersion = carePlanRepository
                .findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId)
                .map(p -> p.getPlanVersion() + 1)
                .orElse(1);

        CarePlan plan = new CarePlan(
                careRecipientId, nextVersion, CarePlanStatus.valueOf(request.status()), request.approvedByCustomerAt());
        carePlanRepository.save(plan);

        EventEnvelope<CarePlanResponse> envelope = outboxRecorder.record(
                "CarePlan", careRecipientId, "care-plan.versioned", carePlanMapper.toResponse(plan));

        return carePlanMapper.toResponse(plan);
    }

    @Override
    @Transactional
    public CarePlanProposalResponse proposeChange(UUID careRecipientId, ProposeCarePlanChangeRequest request) {
        CarePlanProposalResponse response = new CarePlanProposalResponse(
                UUID.randomUUID(), careRecipientId, request.newPlanVersion(), "PROPOSED", Instant.now());

        outboxRecorder.record("CarePlan", careRecipientId, "care-plan.proposed", response);

        return response;
    }
}
