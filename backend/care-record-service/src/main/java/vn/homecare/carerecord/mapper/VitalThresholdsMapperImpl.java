package vn.homecare.carerecord.mapper;

import org.springframework.stereotype.Component;
import vn.homecare.carerecord.dto.request.UpdateVitalThresholdsRequest;
import vn.homecare.carerecord.dto.response.VitalThresholdsResponse;
import vn.homecare.carerecord.entity.VitalThresholds;

/** Manual mapper for VitalThresholds. */
@Component
public class VitalThresholdsMapperImpl implements VitalThresholdsMapper {

    @Override
    public VitalThresholdsResponse toResponse(VitalThresholds entity) {
        return new VitalThresholdsResponse(
                entity.getCareRecipientId(),
                entity.getVitalType().name(),
                entity.getWarnLow() != null ? entity.getWarnLow().doubleValue() : null,
                entity.getWarnHigh() != null ? entity.getWarnHigh().doubleValue() : null,
                entity.getDangerLow() != null ? entity.getDangerLow().doubleValue() : null,
                entity.getDangerHigh() != null ? entity.getDangerHigh().doubleValue() : null);
    }

    @Override
    public VitalThresholds toEntity(UpdateVitalThresholdsRequest request) {
        return new VitalThresholds(
                request.careRecipientId(),
                null,
                request.warnLow() != null ? java.math.BigDecimal.valueOf(request.warnLow()) : null,
                request.warnHigh() != null ? java.math.BigDecimal.valueOf(request.warnHigh()) : null,
                request.dangerLow() != null ? java.math.BigDecimal.valueOf(request.dangerLow()) : null,
                request.dangerHigh() != null ? java.math.BigDecimal.valueOf(request.dangerHigh()) : null);
    }
}
