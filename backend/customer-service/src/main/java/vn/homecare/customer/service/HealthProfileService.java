package vn.homecare.customer.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.customer.dto.request.UpdateHealthProfileRequest;
import vn.homecare.customer.dto.response.HealthProfileResponse;

public interface HealthProfileService {
    HealthProfileResponse getProfile(Jwt jwt, UUID careRecipientId);

    HealthProfileResponse updateProfile(Jwt jwt, UUID careRecipientId, UpdateHealthProfileRequest request);
}
