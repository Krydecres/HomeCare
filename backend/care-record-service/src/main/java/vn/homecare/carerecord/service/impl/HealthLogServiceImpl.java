package vn.homecare.carerecord.service.impl;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.carerecord.client.CaregiverProfileClient;
import vn.homecare.carerecord.client.CustomerCareRecipientClient;
import vn.homecare.carerecord.client.ShiftClient;
import vn.homecare.carerecord.client.dto.CareContextResponse;
import vn.homecare.carerecord.dto.request.HealthLogRequest;
import vn.homecare.carerecord.dto.response.HealthLogResponse;
import vn.homecare.carerecord.dto.response.LiveVisitResponse;
import vn.homecare.carerecord.dto.response.VitalSignsResponse;
import vn.homecare.carerecord.entity.Visit;
import vn.homecare.carerecord.entity.VitalType;
import vn.homecare.carerecord.repository.VisitRepository;
import vn.homecare.carerecord.repository.VitalSignsRepository;
import vn.homecare.carerecord.security.CareRecordActor;
import vn.homecare.carerecord.service.HealthLogService;
import vn.homecare.carerecord.service.VisitService;
import vn.homecare.common.exception.BusinessException;

/** HealthLogService implementation. */
@Service
public class HealthLogServiceImpl implements HealthLogService {

    private final VisitRepository visitRepository;
    private final VitalSignsRepository vitalSignsRepository;
    private final VisitService visitService;
    private final CustomerCareRecipientClient customerClient;
    private final CaregiverProfileClient caregiverClient;
    private final ShiftClient shiftClient;

    public HealthLogServiceImpl(
            VisitRepository visitRepository,
            VitalSignsRepository vitalSignsRepository,
            VisitService visitService,
            CustomerCareRecipientClient customerClient,
            CaregiverProfileClient caregiverClient,
            ShiftClient shiftClient) {
        this.visitRepository = visitRepository;
        this.vitalSignsRepository = vitalSignsRepository;
        this.visitService = visitService;
        this.customerClient = customerClient;
        this.caregiverClient = caregiverClient;
        this.shiftClient = shiftClient;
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
    @Transactional(readOnly = true)
    public LiveVisitResponse getLiveVisit(Jwt jwt, UUID shiftId) {
        Visit visit = visitRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca"));

        if (isCaregiver(jwt)) {
            requireCaregiverExists(jwt);
            UUID caregiverId =
                    caregiverClient.resolveCaregiverId(accountId(jwt)).caregiverId();
            if (!visit.getCaregiverId().equals(caregiverId)) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN, "SHIFT_NOT_ASSIGNED_TO_YOU", "Ca không được giao cho bạn");
            }
        } else if (isCustomerOrElder(jwt)) {
            UUID careRecipientId = resolveCareRecipientId(shiftId);
            requireCareRecipientOwned(jwt, careRecipientId);
        }

        return new LiveVisitResponse(
                visit.getId(),
                visit.getShiftId(),
                visit.getCaregiverId(),
                visit.getStatus(),
                visit.getEnRouteAt(),
                visit.getCheckinAt(),
                visit.getCheckoutAt(),
                null,
                null,
                visit.getUpdatedAt());
    }

    private UUID resolveCareRecipientId(UUID shiftId) {
        var shift = shiftClient.getShift(shiftId);
        if (shift == null || shift.careRecipientId() == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca");
        }
        return shift.careRecipientId();
    }

    @Override
    @Transactional(readOnly = true)
    public HealthLogResponse getHealthLog(Jwt jwt, HealthLogRequest request) {
        requireCareRecipientOwned(jwt, request.careRecipientId());
        requireCaregiverExists(jwt);

        VitalType type = VitalType.BP_SYS;
        if (request.vitalType() != null && !request.vitalType().isBlank()) {
            try {
                type = VitalType.valueOf(request.vitalType());
            } catch (IllegalArgumentException e) {
                type = VitalType.BP_SYS;
            }
        }
        List<VitalSignsResponse> vitals =
                vitalSignsRepository
                        .findByCareRecipientIdAndVitalTypeOrderByMeasuredAtDesc(request.careRecipientId(), type)
                        .stream()
                        .map(v -> new VitalSignsResponse(
                                v.getId(),
                                v.getVisit().getId(),
                                v.getCareRecipientId(),
                                v.getVitalType().name(),
                                v.getValueEnc(),
                                v.getUnit(),
                                v.getMeasuredAt(),
                                v.getAlertLevel()))
                        .toList();

        return new HealthLogResponse(
                request.careRecipientId(),
                vitals,
                request.page() != null ? request.page() : 0,
                request.pageSize() != null ? request.pageSize() : 20,
                (long) vitals.size());
    }
}
