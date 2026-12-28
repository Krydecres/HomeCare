package vn.homecare.carerecord.service.impl;

import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.carerecord.client.CaregiverProfileClient;
import vn.homecare.carerecord.client.CustomerCareRecipientClient;
import vn.homecare.carerecord.client.ShiftClient;
import vn.homecare.carerecord.client.dto.CareContextResponse;
import vn.homecare.carerecord.dto.request.ProposeCarePlanChangeRequest;
import vn.homecare.carerecord.dto.request.UpsertCarePlanRequest;
import vn.homecare.carerecord.dto.response.CarePlanProposalResponse;
import vn.homecare.carerecord.dto.response.CarePlanResponse;
import vn.homecare.carerecord.dto.response.CarePlanTaskResponse;
import vn.homecare.carerecord.entity.CarePlan;
import vn.homecare.carerecord.entity.CarePlanStatus;
import vn.homecare.carerecord.mapper.CarePlanMapper;
import vn.homecare.carerecord.repository.CarePlanRepository;
import vn.homecare.carerecord.repository.CareTaskRepository;
import vn.homecare.carerecord.security.CareRecordActor;
import vn.homecare.carerecord.service.CarePlanService;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

/** CarePlanService implementation (NM-0262 style). */
@Service
public class CarePlanServiceImpl implements CarePlanService {

    private final CarePlanRepository carePlanRepository;
    private final CarePlanMapper carePlanMapper;
    private final OutboxEventRecorder outboxRecorder;
    private final CustomerCareRecipientClient customerClient;
    private final CaregiverProfileClient caregiverClient;
    private final ShiftClient shiftClient;
    private final CareTaskRepository careTaskRepository;

    public CarePlanServiceImpl(
            CarePlanRepository carePlanRepository,
            CarePlanMapper carePlanMapper,
            OutboxEventRecorder outboxRecorder,
            CustomerCareRecipientClient customerClient,
            CaregiverProfileClient caregiverClient,
            ShiftClient shiftClient,
            CareTaskRepository careTaskRepository) {
        this.carePlanRepository = carePlanRepository;
        this.carePlanMapper = carePlanMapper;
        this.outboxRecorder = outboxRecorder;
        this.customerClient = customerClient;
        this.caregiverClient = caregiverClient;
        this.shiftClient = shiftClient;
        this.careTaskRepository = careTaskRepository;
    }

    private UUID accountId(Jwt jwt) {
        return CareRecordActor.accountId(jwt);
    }

    private boolean isCustomerOrElder(Jwt jwt) {
        return CareRecordActor.hasRole(jwt, "CUSTOMER") || CareRecordActor.hasRole(jwt, "ELDER");
    }

    private boolean isCaregiver(Jwt jwt) {
        return CareRecordActor.hasRole(jwt, "CAREGIVER");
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

    private UUID requireCaregiverExists(Jwt jwt) {
        if (isCaregiver(jwt)) {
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
        return null;
    }

    @Override
    @Transactional(readOnly = true)
    public CarePlanResponse getCarePlan(Jwt jwt, UUID careRecipientId, UUID shiftId) {
        requireCareRecipientOwned(jwt, careRecipientId);
        UUID caregiverId = requireCaregiverExists(jwt);
        if (isCaregiver(jwt)) {
            if (shiftId == null) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "SHIFT_NOT_ASSIGNED_TO_YOU", "Cần mã ca đã nhận");
            }
            var shift = shiftClient.getShift(shiftId);
            if (shift == null
                    || !careRecipientId.equals(shift.careRecipientId())
                    || !accountId(jwt).equals(shift.caregiverAccountId())
                    || caregiverId == null
                    || !caregiverId.equals(shift.caregiverId())
                    || !java.util.Set.of("ASSIGNED", "EN_ROUTE", "CHECKED_IN", "CHECKED_OUT")
                            .contains(shift.status())) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN, "SHIFT_NOT_ASSIGNED_TO_YOU", "Ca không được giao cho bạn");
            }
        }
        CarePlan plan = carePlanRepository
                .findTopByCareRecipientIdOrderByPlanVersionDesc(careRecipientId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CARE_PLAN_NOT_FOUND", "Không tìm thấy kế hoạch chăm sóc"));
        var tasks =
                careTaskRepository.findByCarePlanIdAndCarePlanVersion(careRecipientId, plan.getPlanVersion()).stream()
                        .map(task -> new CarePlanTaskResponse(
                                task.getId(),
                                task.getName(),
                                task.getScheduledTime(),
                                task.isRequired(),
                                task.getInstructions(),
                                task.isRequiresMedical()))
                        .toList();
        CarePlanResponse response = carePlanMapper.toResponse(plan);
        return new CarePlanResponse(
                response.careRecipientId(),
                response.planVersion(),
                response.status(),
                response.approvedByCustomerAt(),
                tasks);
    }

    @Override
    @Transactional
    public CarePlanResponse upsertCarePlan(Jwt jwt, UUID careRecipientId, UpsertCarePlanRequest request) {
        requireCareRecipientOwned(jwt, careRecipientId);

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
    public CarePlanProposalResponse proposeChange(Jwt jwt, UUID careRecipientId, ProposeCarePlanChangeRequest request) {
        if (!isCaregiver(jwt)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "INSUFFICIENT_ROLE", "Chỉ CAREGIVER được đề xuất thay đổi kế hoạch");
        }
        requireCaregiverExists(jwt);
        requireCareRecipientOwned(jwt, careRecipientId);

        CarePlanProposalResponse response = new CarePlanProposalResponse(
                UUID.randomUUID(), careRecipientId, request.newPlanVersion(), "PROPOSED", Instant.now());

        outboxRecorder.record("CarePlan", careRecipientId, "care-plan.proposed", response);

        return response;
    }
}
