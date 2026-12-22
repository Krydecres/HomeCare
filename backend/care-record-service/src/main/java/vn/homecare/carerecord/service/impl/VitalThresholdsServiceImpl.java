package vn.homecare.carerecord.service.impl;

import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.carerecord.client.CaregiverProfileClient;
import vn.homecare.carerecord.client.CustomerCareRecipientClient;
import vn.homecare.carerecord.client.dto.CareRecipientOwnershipResponse;
import vn.homecare.carerecord.dto.request.UpdateVitalThresholdsRequest;
import vn.homecare.carerecord.dto.response.VitalThresholdsResponse;
import vn.homecare.carerecord.entity.VitalThresholds;
import vn.homecare.carerecord.entity.VitalType;
import vn.homecare.carerecord.mapper.VitalThresholdsMapper;
import vn.homecare.carerecord.repository.VitalThresholdsRepository;
import vn.homecare.carerecord.service.VitalThresholdsService;
import vn.homecare.common.exception.BusinessException;

/** Ngưỡng chỉ số sinh tồn (API-SV10-018). */
@Service
public class VitalThresholdsServiceImpl implements VitalThresholdsService {

    private final VitalThresholdsRepository thresholdsRepository;
    private final VitalThresholdsMapper thresholdsMapper;
    private final CustomerCareRecipientClient customerClient;
    private final CaregiverProfileClient caregiverClient;

    public VitalThresholdsServiceImpl(
            VitalThresholdsRepository thresholdsRepository,
            VitalThresholdsMapper thresholdsMapper,
            CustomerCareRecipientClient customerClient,
            CaregiverProfileClient caregiverClient) {
        this.thresholdsRepository = thresholdsRepository;
        this.thresholdsMapper = thresholdsMapper;
        this.customerClient = customerClient;
        this.caregiverClient = caregiverClient;
    }

    private boolean isCustomerOrElder(Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        return role != null && (role.equals("CUSTOMER") || role.equals("ELDER"));
    }

    private boolean isCaregiver(Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        return role != null && role.equals("CAREGIVER");
    }

    private void requireCareRecipientOwned(Jwt jwt, UUID careRecipientId) {
        if (isCustomerOrElder(jwt)) {
            CareRecipientOwnershipResponse owned = customerClient.checkOwnership(careRecipientId);
            if (owned == null || !owned.owned()) {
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
                caregiverClient.resolveCaregiverId(UUID.fromString(jwt.getSubject()));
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
    public VitalThresholdsResponse getThresholds(Jwt jwt, UUID careRecipientId, String vitalType) {
        requireCareRecipientOwned(jwt, careRecipientId);
        requireCaregiverExists(jwt);

        VitalType type = VitalType.valueOf(vitalType);
        Optional<VitalThresholds> existing =
                thresholdsRepository.findByCareRecipientIdAndVitalType(careRecipientId, type);
        if (existing.isPresent()) {
            return thresholdsMapper.toResponse(existing.get());
        }

        return new VitalThresholdsResponse(careRecipientId, type.name(), null, null, null, null);
    }

    @Override
    @Transactional
    public VitalThresholdsResponse updateThresholds(
            Jwt jwt, UUID careRecipientId, UpdateVitalThresholdsRequest request) {
        requireCareRecipientOwned(jwt, careRecipientId);
        requireCaregiverExists(jwt);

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
