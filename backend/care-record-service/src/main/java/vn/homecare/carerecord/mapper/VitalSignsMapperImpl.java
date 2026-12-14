package vn.homecare.carerecord.mapper;

import org.springframework.stereotype.Component;
import vn.homecare.carerecord.dto.request.RecordVitalSignsRequest;
import vn.homecare.carerecord.dto.response.VitalSignsResponse;
import vn.homecare.carerecord.entity.AlertLevel;
import vn.homecare.carerecord.entity.VitalSigns;
import vn.homecare.carerecord.entity.VitalType;

/** Manual mapper for VitalSigns. */
@Component
public class VitalSignsMapperImpl implements VitalSignsMapper {

    @Override
    public VitalSignsResponse toResponse(VitalSigns entity) {
        return new VitalSignsResponse(
                entity.getId(),
                entity.getVisit().getId(),
                entity.getCareRecipientId(),
                entity.getVitalType().name(),
                entity.getValueEnc(),
                entity.getUnit(),
                entity.getMeasuredAt(),
                entity.getAlertLevel());
    }

    @Override
    public VitalSigns toEntity(RecordVitalSignsRequest request) {
        return new VitalSigns(
                null,
                null,
                null,
                VitalType.valueOf(request.vitalType()),
                request.value(),
                request.unit(),
                request.measuredAt(),
                AlertLevel.NORMAL);
    }
}
