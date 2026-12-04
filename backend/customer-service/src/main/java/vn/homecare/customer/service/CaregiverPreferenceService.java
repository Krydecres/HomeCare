package vn.homecare.customer.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.customer.dto.request.SetCaregiverPreferenceRequest;
import vn.homecare.customer.dto.response.CaregiverPreferenceResponse;

public interface CaregiverPreferenceService {
    List<CaregiverPreferenceResponse> listMyPreferences(Jwt jwt);

    CaregiverPreferenceResponse setPreference(Jwt jwt, UUID caregiverId, SetCaregiverPreferenceRequest request);

    void removePreference(Jwt jwt, UUID caregiverId);
}
