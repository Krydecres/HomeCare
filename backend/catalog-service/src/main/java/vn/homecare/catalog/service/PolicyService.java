package vn.homecare.catalog.service;

import java.util.List;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.catalog.dto.request.CreatePolicyVersionRequest;
import vn.homecare.catalog.dto.response.PolicyVersionResponse;

public interface PolicyService {
    List<PolicyVersionResponse> listPolicies();

    PolicyVersionResponse getActiveOrByVersion(Integer version);

    PolicyVersionResponse createVersion(Jwt jwt, CreatePolicyVersionRequest request);
}
