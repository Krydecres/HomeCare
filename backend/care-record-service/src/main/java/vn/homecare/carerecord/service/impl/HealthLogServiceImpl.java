package vn.homecare.carerecord.service.impl;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.carerecord.dto.request.HealthLogRequest;
import vn.homecare.carerecord.dto.response.HealthLogResponse;
import vn.homecare.carerecord.dto.response.LiveVisitResponse;
import vn.homecare.carerecord.dto.response.VitalSignsResponse;
import vn.homecare.carerecord.entity.Visit;
import vn.homecare.carerecord.entity.VitalType;
import vn.homecare.carerecord.repository.VisitRepository;
import vn.homecare.carerecord.repository.VitalSignsRepository;
import vn.homecare.carerecord.service.HealthLogService;
import vn.homecare.carerecord.service.VisitService;
import vn.homecare.common.exception.BusinessException;

/** HealthLogService implementation. */
@Service
public class HealthLogServiceImpl implements HealthLogService {

    private final VisitRepository visitRepository;
    private final VitalSignsRepository vitalSignsRepository;
    private final VisitService visitService;

    public HealthLogServiceImpl(
            VisitRepository visitRepository, VitalSignsRepository vitalSignsRepository, VisitService visitService) {
        this.visitRepository = visitRepository;
        this.vitalSignsRepository = vitalSignsRepository;
        this.visitService = visitService;
    }

    @Override
    @Transactional(readOnly = true)
    public LiveVisitResponse getLiveVisit(UUID shiftId) {
        Visit visit = visitRepository
                .findByShiftId(shiftId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "SHIFT_NOT_FOUND", "Không tìm thấy ca"));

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

    @Override
    @Transactional(readOnly = true)
    public HealthLogResponse getHealthLog(HealthLogRequest request) {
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
