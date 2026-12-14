package vn.homecare.carerecord.service.impl;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.carerecord.dto.request.UpdateVitalThresholdsRequest;
import vn.homecare.carerecord.dto.response.VitalThresholdsResponse;
import vn.homecare.carerecord.entity.VitalThresholds;
import vn.homecare.carerecord.entity.VitalType;
import vn.homecare.carerecord.mapper.VitalThresholdsMapper;
import vn.homecare.carerecord.repository.VitalThresholdsRepository;
import vn.homecare.carerecord.service.VitalThresholdsService;

/** VitalThresholdsService implementation. */
@Service
public class VitalThresholdsServiceImpl implements VitalThresholdsService {

    private final VitalThresholdsRepository thresholdsRepository;
    private final VitalThresholdsMapper thresholdsMapper;

    public VitalThresholdsServiceImpl(
            VitalThresholdsRepository thresholdsRepository, VitalThresholdsMapper thresholdsMapper) {
        this.thresholdsRepository = thresholdsRepository;
        this.thresholdsMapper = thresholdsMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public VitalThresholdsResponse getThresholds(UUID careRecipientId, String vitalType) {
        VitalType type = VitalType.valueOf(vitalType);
        Optional<VitalThresholds> existing =
                thresholdsRepository.findByCareRecipientIdAndVitalType(careRecipientId, type);
        if (existing.isPresent()) {
            return thresholdsMapper.toResponse(existing.get());
        }

        // Return default thresholds when care_recipient_id is NULL in DB
        return new VitalThresholdsResponse(careRecipientId, type.name(), null, null, null, null);
    }

    @Override
    @Transactional
    public VitalThresholdsResponse updateThresholds(UUID careRecipientId, UpdateVitalThresholdsRequest request) {
        VitalType type = VitalType.valueOf(request.vitalType());

        VitalThresholds thresholds = thresholdsRepository
                .findByCareRecipientIdAndVitalType(careRecipientId, type)
                .orElseGet(() -> new VitalThresholds(careRecipientId, type, null, null, null, null));

        if (request.warnLow() != null) thresholds.setWarnLow(java.math.BigDecimal.valueOf(request.warnLow()));
        if (request.warnHigh() != null) thresholds.setWarnHigh(java.math.BigDecimal.valueOf(request.warnHigh()));
        if (request.dangerLow() != null) thresholds.setDangerLow(java.math.BigDecimal.valueOf(request.dangerLow()));
        if (request.dangerHigh() != null) thresholds.setDangerHigh(java.math.BigDecimal.valueOf(request.dangerHigh()));
        thresholds.touch();

        thresholdsRepository.save(thresholds);

        return thresholdsMapper.toResponse(thresholds);
    }
}
