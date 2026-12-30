package vn.homecare.carerecord.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.carerecord.dto.request.UpdateVitalThresholdsRequest;
import vn.homecare.carerecord.dto.response.VitalThresholdsResponse;

/** Ngưỡng chỉ số sinh tồn (API-SV10-018). */
public interface VitalThresholdsService {

    VitalThresholdsResponse getThresholds(Jwt jwt, UUID careRecipientId, String vitalType);

    VitalThresholdsResponse updateThresholds(Jwt jwt, UUID careRecipientId, UpdateVitalThresholdsRequest request);
}
