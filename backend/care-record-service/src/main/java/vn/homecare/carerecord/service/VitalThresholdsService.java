package vn.homecare.carerecord.service;

import java.util.UUID;
import vn.homecare.carerecord.dto.request.UpdateVitalThresholdsRequest;
import vn.homecare.carerecord.dto.response.VitalThresholdsResponse;

/** Ngưỡng chỉ số sinh tồn (API-SV10-018). */
public interface VitalThresholdsService {

    VitalThresholdsResponse getThresholds(UUID careRecipientId, String vitalType);

    VitalThresholdsResponse updateThresholds(UUID careRecipientId, UpdateVitalThresholdsRequest request);
}
